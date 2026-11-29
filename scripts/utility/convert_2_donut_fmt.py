"""
Write metadata.jsonl for Donut from the JSON and JPG files in a dataset directory and its subdirectories.

A document is a JSON file and a JPG file with the same directory and name stem, for example
invoice_Amazon_3.json and invoice_Amazon_3.jpg. The script reports and skips each document that does not
have the two files.

Usage: python convert_2_donut_fmt.py --dataset_dir /path/to/dataset [--doc_type invoice]
"""

import json
import re
from pathlib import Path
from argparse import ArgumentParser


def convert_to_donut(dataset_dir, doc_type=None):
    """Write dataset_dir/metadata.jsonl and return the skipped documents.

    doc_type: use only the files that have this type as the first part of their name, for example invoice in
    invoice_Amazon_3.json or payslip in payslip-1.jpg.
    """
    root = Path(dataset_dir)
    documents = {}
    for path in sorted(root.rglob("*")):
        if path.suffix in (".json", ".jpg") and doc_type in (None, re.split(r"[_-]", path.stem, maxsplit=1)[0]):
            documents.setdefault(path.with_suffix(""), {})[path.suffix] = path
    jlines = []
    skipped = []
    for stem, files in documents.items():
        missing = [suffix for suffix in (".json", ".jpg") if suffix not in files]
        if missing:
            skipped.append(f"{stem.relative_to(root).as_posix()}: no {missing[0]} file")
            continue
        with open(files[".json"], "r", encoding="utf-8") as ojp:
            gt = json.load(ojp)
        jline = {}
        jline["file_name"] = files[".jpg"].relative_to(root).as_posix()
        jline["ground_truth"] = json.dumps({"gt_parse": gt})
        jlines.append(jline)
    with open(root / "metadata.jsonl", "w", encoding="utf-8") as mj:
        for jline in jlines:
            mj.write(json.dumps(jline))
            mj.write("\n")
    for document in skipped:
        print(f"Skipped {document}")
    print(f"Wrote {len(jlines)} documents to {root / 'metadata.jsonl'}, skipped {len(skipped)}")
    return skipped


if __name__ == "__main__":
    parser = ArgumentParser("Convert jsons to metadata jsonl")
    parser.add_argument("-d", "--dataset_dir", dest="dataset_dir")
    parser.add_argument("-t", "--doc_type", dest="doc_type", help="for example invoice, payslip or receipt")
    args = parser.parse_args()

    convert_to_donut(args.dataset_dir, args.doc_type)
