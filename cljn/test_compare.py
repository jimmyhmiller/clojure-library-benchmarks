"""Regression tests for selecting, validating and summarizing benchmark data."""

import tempfile
from pathlib import Path
import unittest
from zipfile import ZipFile

from checks import describe, expose_clj
from measure import parse
from report import check_rounds, native_payload
from resources import rotated, validate


class ProtocolTests(unittest.TestCase):
    def test_native_report_publishes_only_the_requested_pair(self):
        values = dict(coil=10, cljn=20, jvm=30)
        rows = [dict(runtime=key) for key in values]
        source = dict(info=dict(java="reference", snapshot="current"),
                      probes={"check": dict(jvm=7, cljn=7)}, libraries={}, rgb="",
                      times={"fib": values}, files={"hello": values},
                      resources=rows, samples=rows)
        report = native_payload(source)
        self.assertEqual({"snapshot": "current"}, report["info"])
        self.assertEqual({"expected": 7, "cljn": 7}, report["probes"]["check"])
        for key in ("resources", "samples"):
            self.assertEqual(["coil", "cljn"], [row["runtime"] for row in report[key]])
        for values in (report["times"]["fib"], report["files"]["hello"]):
            self.assertEqual({"coil": 10, "cljn": 20}, values)

    def test_no_partial_duplicate_or_invalid_samples(self):
        first = "RESULT a 1.2e5 1.1e5 133000 2 5\n"
        second = "RESULT b 10 8 11 1024 109\n"
        self.assertEqual(120000, parse(first + second, ["a", "b"])["a"]["ns"])
        for text in [first, first + first + second, second + first,
                     first + second.replace(" 10 ", " nan "),
                     first + second.replace(" 8 ", " 12 "),
                     first + second.replace(" 109", " 4")]:
            with self.subTest(text=text), self.assertRaises(ValueError):
                parse(text, ["a", "b"])

    def test_unescaped_json_round_trip(self):
        with tempfile.TemporaryDirectory() as path:
            cwd = Path(path)
            (cwd / "orders.json").write_text(r'{"a\/b":1, "c":3}')
            actual = cwd / "roundtrip.json"
            actual.write_text('{"c":3,"a/b":1}')
            validate(cwd, "orders", "PASS 1\n", ["PASS 1"])
            actual.write_text('{"a/b":2,"c":3}')
            with self.assertRaises(ValueError):
                validate(cwd, "orders", "PASS 1\n", ["PASS 1"])

    def test_only_expose_unavailable_implementations(self):
        with tempfile.TemporaryDirectory() as path:
            jars = [Path(path) / name for name in ["source.jar", "portable.jar"]]
            with ZipFile(jars[0], "w") as a:
                a.writestr("a/thing.clj", "plain")
                a.writestr("b/thing.clj", "other")
            with ZipFile(jars[1], "w") as b:
                b.writestr("a/thing.cljc", "original")
            output = Path(path) / "extra.jar"
            expose_clj(list(map(str, jars)), output)
            with ZipFile(output) as c:
                self.assertEqual(c.namelist(), ["b/thing.cljc"])
                self.assertEqual(c.read("b/thing.cljc"), b"other")

    def test_every_runtime_needs_each_round_once(self):
        runtimes = {"coil", "cljn"}
        runs = [dict(runtime=rt, round=i) for i in (1, 2) for rt in sorted(runtimes)]
        check_rounds(runs, runtimes)
        for records in [runs[:-1], runs[1:], runs[::2], runs + [runs[0]]]:
            with self.subTest(records=records), self.assertRaises(ValueError):
                check_rounds(records, runtimes)

    def test_rotation_and_errors(self):
        self.assertEqual(rotated(["a", "b", "c"], 4), ["b", "c", "a"])
        self.assertEqual(describe(124, ""), "timeout")
        self.assertEqual(describe(1, ' :cause "The module foo"'), "The module foo")


if __name__ == "__main__":
    unittest.main()
