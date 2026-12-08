import re
from typing import Any

# 围栏代码块：先剥掉，避免把代码里的数组下标 b[3] 当成引用
_CODE_BLOCK = re.compile(r"```.*?```", re.S)
# 引用编号：[1] [12]
_CITE_PATTERN = re.compile(r"\[(\d+)\]")
# 「确实没查到」的措辞：出现这些不算幻觉
_NOT_FOUND_HINTS = ("未找到", "没有找到", "未提及", "无法回答", "暂无相关", "资料中未", "没有相关")

_MAX_WARNING_LEN = 240


def check_answer(answer: str,citations:list[dict])->dict[str,Any]:
    """校验回答中的引用编号是否都来自 citations（1 基序号）。

        返回三个字段，可直接展开进 SSE 的 end 事件：
          citationWarning: str | None  有问题时的提示文案，没问题为 None
          citedIndexes:    list[int]   回答里出现的编号（去重升序）
          invalidIndexes:  list[int]   不在 citations 里的编号
        """
    text=_CODE_BLOCK.sub("",answer or "")
    cited=sorted({int(m) for m in _CITE_PATTERN.findall(text)})
    valid={int(c.get("index") or 0) for c in (citations or [])}
    invalid=[i for i in cited if i not in valid]

    warning:str|None=None
    if invalid:
        nums="".join(f"[{i}]"for i in invalid)
        warning=f"回答引用了不存在的来源{nums}，可能存在编造"
    elif not citations and len(text.strip())>=20 and not any(h in text for h in _NOT_FOUND_HINTS):
        warning="回答中未引用任何知识库内容，可能是模型自行生成"

    if warning and len(warning)> _MAX_WARNING_LEN:
        warning=warning[:_MAX_WARNING_LEN]+"..."
    return {
        "citationWarning":warning,
        "citedIndexes":cited,
        "invalidIndexes":invalid
    }

