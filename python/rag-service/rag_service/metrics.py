"""业务指标（Prometheus）

只暴露三类「需要人盯着」的指标：
  rag_ingest_total{status}   解析入库结果（success / skipped / failed / retry）
  rag_search_total{outcome}  检索结果（hit / miss / error）
  rag_consumer_up            消费者协程是否存活（1 存活 / 0 异常退出）

JVM/Python 进程自身指标由 prometheus_client 默认采集器提供。
"""
from prometheus_client import Counter, Gauge

INGEST_TOTAL = Counter(
    "rag_ingest_total",
    "文档解析入库结果计数",
    ["status"],
)

SEARCH_TOTAL = Counter(
    "rag_search_total",
    "知识库检索结果计数",
    ["outcome"],
)

CONSUMER_UP = Gauge(
    "rag_consumer_up",
    "Redis Stream 消费者协程存活状态（1=存活）",
)


def count_ingest(status: str) -> None:
    INGEST_TOTAL.labels(status=status).inc()


def count_search(outcome: str) -> None:
    SEARCH_TOTAL.labels(outcome=outcome).inc()
