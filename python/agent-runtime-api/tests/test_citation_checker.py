"""P2-5 引用校验单测：直接跑，无需 pytest

    cd python/agent-runtime-api
    .venv/Scripts/python.exe tests/test_citation_checker.py
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.citation_checker import check_answer  # noqa: E402

CASES = []


def case(name, answer, citations, expect_warning, expect_cited=None, expect_invalid=None):
    CASES.append((name, answer, citations, expect_warning, expect_cited, expect_invalid))


# ① 正常引用：[1] 存在 → 无告警
case("正常引用", "押金将在 7 个工作日内退还[1]。", [{"index": 1}, {"index": 2}],
     False, [1], [])

# ② 编造引用：[5] 不在 citations 里 → 告警且提示含 [5]
case("编造引用", "租金按月支付[1]，逾期按日千分之五计息[5]。", [{"index": 1}, {"index": 2}],
     True, [1, 5], [5])

# ③ 无依据：citations 为空 + 长回答且无"未找到" → 告警
case("无依据回答", "根据相关规定，业主应当在每月五日前缴纳当月物业管理费用，逾期将产生滞纳金。", [],
     True, [], [])

# ④ 诚实拒答：citations 为空但明确说没查到 → 不告警
case("诚实拒答", "知识库中未找到相关资料，建议咨询物业服务中心。", [],
     False, [], [])

# ⑤ 代码误伤：围栏代码块里的 a[3] 不应被当成引用
case("代码块误伤", "示例代码：\n```java\nint x = a[3];\n```\n以上仅为演示。", [{"index": 1}],
     False, [], [])

# ⑥ 不标注号：模型没写 [n] 但 citations 有 → 不告警（避免噪音）
case("未标注编号", "押金会在交接完成后一周内退还。", [{"index": 1}, {"index": 2}],
     False, [], [])

# ⑦ 编号越界 + 代码块混合：代码块里的 [9] 忽略，正文里的 [7] 报错
case("正文越界+代码块", "参考[7]的条款。\n```python\nv = arr[9]\n```", [{"index": 1}],
     True, [7], [7])


def main():
    passed = failed = 0
    for name, answer, citations, expect_warning, exp_cited, exp_invalid in CASES:
        r = check_answer(answer, citations)
        w = r["citationWarning"]
        ok = (w is not None) == expect_warning
        if exp_cited is not None:
            ok = ok and r["citedIndexes"] == exp_cited
        if exp_invalid is not None:
            ok = ok and r["invalidIndexes"] == exp_invalid
        if ok:
            passed += 1
            print(f"  ✓ {name}: warning={w!r} cited={r['citedIndexes']} invalid={r['invalidIndexes']}")
        else:
            failed += 1
            print(f"  ✗ {name}: 期望 warning={'有' if expect_warning else '无'} "
                  f"cited={exp_cited} invalid={exp_invalid}，"
                  f"实际 warning={w!r} cited={r['citedIndexes']} invalid={r['invalidIndexes']}")
    print(f"\n通过 {passed} / 失败 {failed}")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
