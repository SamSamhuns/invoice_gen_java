"""
Regression test for convert_2_donut_fmt.py (DATA-2). It uses only the Python standard library.

Usage: python -m unittest discover -s scripts/utility -p "test_*.py"
"""

import json
import tempfile
import unittest
from pathlib import Path

from convert_2_donut_fmt import convert_to_donut


class ConvertToDonutTest(unittest.TestCase):

    def test_pairs_files_by_stem_and_skips_incomplete_documents(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "sub").mkdir()
            # invoice_A_2 has no JPG and invoice_A_4 has no JSON. Thus there are 3 JSON and 3 JPG files.
            for name in ["invoice_A_1.json", "invoice_A_1.jpg", "invoice_A_2.json", "invoice_A_4.jpg",
                         "sub/invoice_B_3.json", "sub/invoice_B_3.jpg"]:
                path = root / name
                path.write_text(json.dumps({"stem": path.stem}) if path.suffix == ".json" else "jpg")

            skipped = convert_to_donut(tmp)

            lines = (root / "metadata.jsonl").read_text(encoding="utf-8").splitlines()
            pairs = {}
            for line in lines:
                jline = json.loads(line)
                pairs[jline["file_name"]] = json.loads(jline["ground_truth"])["gt_parse"]["stem"]
            self.assertEqual(pairs, {"invoice_A_1.jpg": "invoice_A_1", "sub/invoice_B_3.jpg": "invoice_B_3"})
            self.assertEqual(skipped, ["invoice_A_2: no .jpg file", "invoice_A_4: no .json file"])


if __name__ == "__main__":
    unittest.main()
