<template>
  <div class="space-y-6">
    <header class="flex flex-wrap items-end justify-between gap-2">
      <p class="page-subtitle !mt-0">按用途浏览你的 Agent 与知识库。</p>
      <mdui-button variant="text" icon="refresh" :disabled="creating" @click="reload">
        刷新
      </mdui-button>
    </header>

    <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3 sm:gap-4">
      <SpotlightCard
        v-for="c in categories"
        :key="c.title"
        class-name="!p-5 !rounded-3xl !border-outline-variant/40 bg-surface-container cursor-pointer"
        :spotlight-color="`${palette.primary}2e`"
      >
        <button type="button" class="w-full text-left cursor-pointer" @click="run(c)">
          <div class="flex items-start gap-4">
            <span class="inline-flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl" :class="c.tone">
              <mdui-icon :name="c.icon" class="text-[24px]"></mdui-icon>
            </span>
            <div class="min-w-0">
              <div class="font-medium text-on-surface">{{ c.title }}</div>
              <div class="mt-1 text-sm text-on-surface-variant">{{ c.desc }}</div>
            </div>
          </div>

          <div class="mt-5 flex items-center justify-between">
            <span
              class="rounded-full px-3 py-1 text-xs"
              :class="
                c.kind === 'nav'
                  ? 'bg-primary-container text-on-primary-container'
                  : 'bg-surface-container-highest text-on-surface-variant'
              "
            >
              <template v-if="c.kind === 'nav'">去使用</template>
              <template v-else-if="busyTitle === c.title">创建中…</template>
              <template v-else>一键创建</template>
            </span>
            <mdui-icon name="arrow_forward" class="text-on-surface-variant"></mdui-icon>
          </div>
        </button>
      </SpotlightCard>
    </div>

    <!-- 已有 Agent：让"分类"不止是静态卡片 -->
    <section v-if="agentGroups.length" class="m3-card p-4 sm:p-5">
      <h2 class="text-sm font-medium text-on-surface-variant">你的 Agent</h2>
      <div class="mt-3 flex flex-col gap-2">
        <div
          v-for="a in agentGroups"
          :key="a.agentId"
          class="flex flex-wrap items-center gap-2 rounded-2xl border border-outline-variant/40 px-3 py-2"
        >
          <span class="min-w-0 flex-1">
            <span class="block truncate text-sm text-on-surface">{{ a.agentName }}</span>
            <span class="mt-0.5 block truncate text-xs text-on-surface-variant">
              {{ a.modelName }} · {{ a.ragEnable ? "启用知识库" : "不使用知识库" }}
            </span>
          </span>
          <mdui-button variant="text" @click="openAgent(a.agentId)">配置</mdui-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import SpotlightCard from "../components/SpotlightCard.vue";
import { useTheme } from "../composables/useTheme";
import { agentApi, type AgentResponse } from "../api/agent";
import { toast } from "../composables/useToast";

const { palette } = useTheme();
const router = useRouter();

type Category = {
  title: string;
  desc: string;
  icon: string;
  tone: string;
  kind: "nav" | "template";
  path?: string;
  preset?: { systemPrompt: string; ragEnable: boolean; agentName: string };
};

const categories: Category[] = [
  {
    title: "客服问答",
    desc: "面向用户的常见问题解答",
    icon: "support_agent",
    tone: "bg-primary-container text-on-primary-container",
    kind: "template",
    preset: {
      agentName: "客服问答助手",
      ragEnable: true,
      systemPrompt:
        "你是企业的客服助手。优先依据知识库内容回答，语气简洁礼貌，给出可执行的处理步骤；" +
        "知识库中没有的信息必须回答「知识库中未找到相关资料」，不要编造；引用来源时在句末标注 [编号]。",
    },
  },
  {
    title: "知识检索",
    desc: "基于知识库的 RAG 检索",
    icon: "travel_explore",
    tone: "bg-tertiary-container text-on-tertiary-container",
    kind: "nav",
    path: "/profile/knowledge",
  },
  {
    title: "内容创作",
    desc: "文案、摘要与改写",
    icon: "edit_note",
    tone: "bg-secondary-container text-on-secondary-container",
    kind: "template",
    preset: {
      agentName: "内容创作助手",
      ragEnable: false,
      systemPrompt:
        "你是中文内容创作助手。根据用户给的主题产出结构清晰的文案/摘要/改写版本，语言自然、避免套话；" +
        "需要多种风格时先给要点，再给最终稿。",
    },
  },
  {
    title: "数据分析",
    desc: "表格与报表解读",
    icon: "insights",
    tone: "bg-secondary-container text-on-secondary-container",
    kind: "template",
    preset: {
      agentName: "数据分析助手",
      ragEnable: false,
      systemPrompt:
        "你是数据分析助手。解读表格或指标时先给结论，再给依据（计算过程/口径），指出异常值与可能原因；" +
        "数据不足时明确说明缺什么，不要臆测。",
    },
  },
  {
    title: "代码助手",
    desc: "代码生成与审查",
    icon: "code",
    tone: "bg-primary-container text-on-primary-container",
    kind: "template",
    preset: {
      agentName: "代码助手",
      ragEnable: false,
      systemPrompt:
        "你是资深工程师。给出代码前先用一两句话说明思路；代码要可运行、带必要注释；" +
        "审查代码时按「问题 / 风险 / 改法」三段输出，指出具体的行或函数。",
    },
  },
  {
    title: "更多",
    desc: "自定义你的 Agent",
    icon: "add_circle_outline",
    tone: "bg-surface-container-highest text-on-surface",
    kind: "nav",
    path: "/profile/agent",
  },
];

const busyTitle = ref("");
const creating = computed(() => !!busyTitle.value);
const agents = ref<AgentResponse[]>([]);

const reload = async () => {
  try {
    const res = await agentApi.list({ pageNum: 1, pageSize: 50 });
    agents.value = res.list;
  } catch {
    // 分类页是导航入口，列表失败不阻塞使用
    agents.value = [];
  }
};

const agentGroups = computed(() => agents.value.filter((a) => a.status === 1).slice(0, 6));

const openAgent = (agentId: number) => router.push(`/profile/agent?agentId=${agentId}`);

const run = async (c: Category) => {
  if (c.kind === "nav") {
    if (c.path) router.push(c.path);
    return;
  }
  if (busyTitle.value) return;

  const preset = c.preset!;
  busyTitle.value = c.title;
  try {
    const id = await agentApi.create({
      agentName: preset.agentName,
      description: c.desc,
      systemPrompt: preset.systemPrompt,
      modelName: "glm-4-flash",
      ragEnable: preset.ragEnable,
      maxToken: 2048,
      temperature: 0.7,
      topK: 3,
    });
    toast.success("模板 Agent 已创建", `${preset.agentName}（id=${id}），可在配置页微调`);
    await reload();
    router.push(`/profile/agent?agentId=${id}`);
  } catch (e) {
    toast.error("创建失败", (e as Error).message);
  } finally {
    busyTitle.value = "";
  }
};

onMounted(reload);
</script>
