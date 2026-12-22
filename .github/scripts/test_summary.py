#!/usr/bin/env python3
"""Turn TestNG's testng-results.xml into a Markdown summary for the GitHub Actions job page.

Usage: test_summary.py <path/to/testng-results.xml>  (prints Markdown; CI appends it to $GITHUB_STEP_SUMMARY)

Shows the totals, every failed test with the first line of its error, and tests that only passed after a
retry, so a flaky test is visible on the run page even when the run is green. Never exits non-zero:
the test step itself decides whether the run fails.
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

MAX_MESSAGE = 200


def first_line(text):
    line = (text or "").strip().splitlines()[0] if (text or "").strip() else ""
    return line if len(line) <= MAX_MESSAGE else line[:MAX_MESSAGE - 3] + "..."


def md_cell(text):
    """Keep table cells on one line and stop '|' from splitting them."""
    return text.replace("|", "\\|").replace("\n", " ")


def summarise(results_file):
    path = Path(results_file)
    if not path.is_file():
        return ("## Test results\n\n"
                f"No TestNG results at `{results_file}`: the build stopped before any test ran "
                "(see the test step's log).\n")

    root = ET.parse(path).getroot()
    totals = {key: int(root.get(key, 0)) for key in ("total", "passed", "failed", "skipped")}

    failed, retried = [], []
    for test_class in root.iter("class"):
        for method in test_class.iter("test-method"):
            if method.get("is-config") == "true":
                continue  # @BeforeMethod/@AfterMethod etc. are not tests
            name = f"{test_class.get('name', '').rsplit('.', 1)[-1]}.{method.get('name')}"
            status = method.get("status")
            if status == "FAIL":
                exception = method.find("exception")
                message = ""
                if exception is not None:
                    message = exception.findtext("message") or exception.get("class", "")
                failed.append((name, first_line(message)))
            elif status == "SKIP" and method.get("retried") == "true":
                retried.append(name)

    icon = "✅" if totals["failed"] == 0 else "❌"
    lines = [
        f"## {icon} Test results",
        "",
        "| Total | Passed | Failed | Skipped |",
        "|---:|---:|---:|---:|",
        f"| {totals['total']} | {totals['passed']} | {totals['failed']} | {totals['skipped']} |",
        "",
    ]
    if failed:
        lines += ["### Failed tests", "", "| Test | Error |", "|---|---|"]
        lines += [f"| `{md_cell(name)}` | {md_cell(message)} |" for name, message in failed]
        lines.append("")
    if retried:
        # TestNG reports each retried attempt as a SKIP; listing them keeps flaky tests visible.
        lines += ["### Retried attempts (flaky candidates)", ""]
        lines += [f"- `{name}`" for name in sorted(set(retried))]
        lines.append("")
    lines.append("Screenshots, page HTML and API request/response details are in the Allure report artifact.")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: test_summary.py <testng-results.xml>")
    try:
        print(summarise(sys.argv[1]))
    except ET.ParseError as error:
        print(f"## Test results\n\nCould not parse `{sys.argv[1]}`: {error}\n")
