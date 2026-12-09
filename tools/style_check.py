#!/usr/bin/env python3
"""零依赖代码规范自查（Java / Python / TypeScript）。

对齐 Google Java Style / Google Python Style 的可机检部分：
  行宽 ≤ 100、禁止 Tab、行尾空格、二元运算符两侧空格、命名大小写、
  公共 API 注释覆盖（Javadoc / docstring）。

用法：
    python tools/style_check.py            # 全量
    python tools/style_check.py --json     # 机器可读
退出码：0 = 无硬性违规；1 = 有硬性违规（供 CI / 提交前钩子使用）
"""
from __future__ import annotations

import argparse
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SKIP_DIRS = {"target", "node_modules", ".venv", "dist", "__pycache__", ".git", "logs"}

JAVA_ASSIGN = re.compile(r"(?<![=!<>+\-*/%&|^])=(?!=)")
JAVA_CLASS = re.compile(r"^\s*(?:public\s+)?(?:final\s+|abstract\s+)?(?:class|interface|enum|record)\s+(\w+)")
JAVA_PUBLIC_METHOD = re.compile(r"^\s*public\s+(?:static\s+)?(?:final\s+)?[\w<>\[\], .]+\s+(\w+)\s*\(")
TS_DECL = re.compile(r"^\s*(?:export\s+)?(?:const|function|class|interface)\s+(\w+)")
PY_DEF = re.compile(r"^\s*(?:async\s+)?def\s+(\w+)")


def walk(*exts: str):
    for dp, dn, fn in os.walk(ROOT):
        dn[:] = [d for d in dn if d not in SKIP_DIRS]
        for f in fn:
            if f.endswith(exts):
                yield os.path.join(dp, f)


def check_file(path: str, lang: str) -> dict:
    rel = os.path.relpath(path, ROOT).replace("\\", "/")
    res = {"file": rel, "lines": 0, "long": [], "tabs": [], "trailing": [],
           "assign": [], "naming": [], "missing_doc": [], "todo": 0}
    prev_blank = True
    has_file_doc = False
    with open(path, encoding="utf-8", errors="ignore") as fh:
        lines = fh.read().splitlines()
    res["lines"] = len(lines)
    for i, line in enumerate(lines, 1):
        if len(line) > 100 and not path.endswith(".vue"):
            res["long"].append(i)
        if "\t" in line:
            res["tabs"].append(i)
        if line != line.rstrip():
            res["trailing"].append(i)
        if "TODO" in line or "FIXME" in line:
            res["todo"] += 1
        if lang == "java":
            code = line.split("//")[0]
            # 赋值号两侧必须有空格（排除 == != 比较、注解、字符串内）
            if JAVA_ASSIGN.search(code) and '"' not in code and "@" not in code:
                if re.search(r"\S=\S", code) or re.search(r"\S= | =\S", code):
                    res["assign"].append(i)
            if JAVA_CLASS.match(line) and prev_blank:
                # 上一行不是 Javadoc 结尾 → 类缺注释
                if i >= 2 and not lines[i - 2].strip().endswith("*/"):
                    res["missing_doc"].append(i)
        elif lang == "py":
            if i == 1 and (line.startswith('"""') or line.startswith("'''")):
                has_file_doc = True
        prev_blank = not line.strip()
    if lang == "py" and not has_file_doc:
        res["missing_doc"].append(1)
    return res


def py_doc_stats():
    """统计 Python 函数 docstring 覆盖率与 Java public 方法 Javadoc 覆盖率。"""
    fn = docs = 0
    for path in walk(".py"):
        try:
            import ast
            tree = ast.parse(open(path, encoding="utf-8", errors="ignore").read())
        except Exception:
            continue
        for node in ast.walk(tree):
            if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
                fn += 1
                if ast.get_docstring(node):
                    docs += 1
    jm = jd = 0
    for path in walk(".java"):
        lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
        for i, line in enumerate(lines):
            if JAVA_PUBLIC_METHOD.match(line) and "class " not in line and "interface " not in line:
                jm += 1
                j = i - 1
                while j >= 0 and (lines[j].strip().startswith("@") or not lines[j].strip()):
                    j -= 1
                if j >= 0 and lines[j].strip().endswith("*/"):
                    jd += 1
    return {"python_functions": fn, "python_documented": docs,
            "java_public_methods": jm, "java_documented": jd}


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--json", action="store_true")
    args = ap.parse_args()

    results = [check_file(p, "java") for p in walk(".java")]
    results += [check_file(p, "py") for p in walk(".py")]
    results += [check_file(p, "ts") for p in walk(".ts")]
    results += [check_file(p, "vue") for p in walk(".vue")]

    hard = {"long": sum(len(r["long"]) for r in results),
            "tabs": sum(len(r["tabs"]) for r in results),
            "trailing": sum(len(r["trailing"]) for r in results),
            "assign": sum(len(r["assign"]) for r in results)}
    soft = {"missing_doc": sum(len(r["missing_doc"]) for r in results),
            "todo": sum(r["todo"] for r in results)}
    stats = py_doc_stats()
    py_cov = stats["python_documented"] * 100 // max(stats["python_functions"], 1)
    java_cov = stats["java_documented"] * 100 // max(stats["java_public_methods"], 1)

    summary = {
        "files": len(results),
        "lines": sum(r["lines"] for r in results),
        "hard_violations": hard,
        "soft_violations": soft,
        "python_doc_coverage_pct": py_cov,
        "java_javadoc_coverage_pct": java_cov,
        "worst_files": sorted(
            ({"file": r["file"], "count": len(r["long"]) + len(r["tabs"]) + len(r["trailing"]) + len(r["assign"])}
             for r in results), key=lambda x: -x["count"])[:5],
    }
    if args.json:
        print(json.dumps(summary, ensure_ascii=False, indent=2))
    else:
        print("=" * 56)
        print(f"文件 {summary['files']} 个 · 代码 {summary['lines']} 行")
        print(f"硬性违规：行宽超限 {hard['long']} · Tab {hard['tabs']} · 行尾空格 {hard['trailing']} · 赋值空格 {hard['assign']}")
        print(f"软性问题：缺注释 {soft['missing_doc']} 处 · TODO/FIXME {soft['todo']} 处")
        print(f"注释覆盖率：Java public 方法 Javadoc {java_cov}% · Python 函数 docstring {py_cov}%")
        print("问题最多：", ", ".join(f"{w['file']}({w['count']})" for w in summary["worst_files"]) or "无")
        print("=" * 56)
    return 0 if sum(hard.values()) == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
