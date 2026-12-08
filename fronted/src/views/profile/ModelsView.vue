<template>
  <div class="space-y-6">
    <header class="flex flex-wrap items-end justify-between gap-2">
      <p class="page-subtitle !mt-0">
        自己定义模型（模型名 + Base URL + API Key）。<b>仅你自己可见可用</b>，其他账号既看不到也用不了。
      </p>
      <mdui-button icon="add" @click="openCreate">新建模型</mdui-button>
    </header>

    <section v-if="!loading && !models.length" class="m3-card flex flex-col items-center gap-3 px-5 py-16 text-on-surface-variant">
      <mdui-icon name="smart_toy" class="text-5xl opacity-50"></mdui-icon>
      <span class="text-sm">还没有私有模型</span>
      <span class="text-xs opacity-60">支持任意 OpenAI 兼容端点（/v1/chat/completions）</span>
    </section>

    <section v-else class="space-y-3">
      <div v-for="m in models" :key="m.id" class="m3-card flex flex-wrap items-center gap-3 p-4">
        <span class="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-primary-container text-on-primary-container">
          <mdui-icon name="smart_toy--outlined" class="text-[20px]"></mdui-icon>
        </span>
        <span class="min-w-0 flex-1">
          <span class="block truncate text-sm font-medium text-on-surface">{{ m.label || m.modelName }}</span>
          <span class="mt-0.5 block truncate text-xs text-on-surface-variant">
            {{ m.modelName }} · {{ m.baseUrl }} · Key {{ m.apiKeyMask || "—" }} · 单价 {{ m.inputPrice ?? 0 }}/{{ m.outputPrice ?? 0 }} 元每百万
          </span>
        </span>
        <span class="rounded-full px-2.5 py-1 text-xs"
              :class="m.status === 1 ? 'bg-primary-container text-on-primary-container' : 'bg-surface-container-highest text-on-surface-variant'">
          {{ m.status === 1 ? "启用" : "停用" }}
        </span>
        <mdui-button-icon icon="edit--outlined" title="编辑" @click="openEdit(m)"></mdui-button-icon>
        <mdui-button-icon icon="delete--outlined" title="删除" @click="remove(m)"></mdui-button-icon>
      </div>
    </section>

    <mdui-dialog :open="dialogOpen" class="w-[min(92vw,30rem)]" @closed="dialogOpen = false">
      <div slot="headline">{{ editing ? "编辑模型" : "新建模型" }}</div>
      <div class="flex flex-col gap-4 pt-1">
        <label class="flex flex-col gap-1">
          <span class="text-xs text-on-surface-variant">模型标识 *</span>
          <input class="m3-input" :disabled="!!editing" placeholder="glm-4-flash / my-llama"
                 :value="form.modelName" @input="onInput('modelName', $event)" />
          <span class="text-xs text-on-surface-variant opacity-70">创建后不可修改</span>
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-xs text-on-surface-variant">展示名（选填）</span>
          <input class="m3-input" placeholder="我的 GLM"
                 :value="form.label" @input="onInput('label', $event)" />
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-xs text-on-surface-variant">Base URL *</span>
          <input class="m3-input" placeholder="https://api.example.com/v1"
                 :value="form.baseUrl" @input="onInput('baseUrl', $event)" />
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-xs text-on-surface-variant">API Key {{ editing ? "（留空不修改）" : "*" }}</span>
          <input class="m3-input" type="password" placeholder="sk-..."
                 :value="form.apiKey" @input="onInput('apiKey', $event)" />
          <span class="text-xs text-on-surface-variant opacity-70">
            {{ editing ? "已配置：" + (editing.apiKeyMask || "未配置") : "AES-GCM 加密存储，不回显" }}
          </span>
        </label>
        <div class="flex gap-3">
          <label class="flex flex-1 flex-col gap-1">
            <span class="text-xs text-on-surface-variant">输入单价（元/百万）</span>
            <input class="m3-input" type="number" step="0.000001" min="0" placeholder="0"
                   :value="form.inputPrice" @input="onInput('inputPrice', $event)" />
          </label>
          <label class="flex flex-1 flex-col gap-1">
            <span class="text-xs text-on-surface-variant">输出单价（元/百万）</span>
            <input class="m3-input" type="number" step="0.000001" min="0" placeholder="0"
                   :value="form.outputPrice" @input="onInput('outputPrice', $event)" />
          </label>
        </div>
      </div>
      <mdui-button slot="action" variant="text" @click="dialogOpen = false">取消</mdui-button>
      <mdui-button slot="action" :loading="saving" @click="save">保存</mdui-button>
    </mdui-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { confirm } from "mdui";
import { modelApi, type UserModelResponse } from "../../api/model";
import { toast } from "../../composables/useToast";

const models = ref<UserModelResponse[]>([]);
const loading = ref(false);
const dialogOpen = ref(false);
const editing = ref<UserModelResponse | null>(null);
const saving = ref(false);
const form = reactive({ modelName: "", label: "", baseUrl: "", apiKey: "", inputPrice: "", outputPrice: "" });

/** 自定义元素 mdui-text-field 的 event 没有类型，统一在这里收窄，避免模板里 $event.target 推断失败 */
const onInput = (key: keyof typeof form, e: Event) => {
  form[key] = (e.target as HTMLInputElement).value;
};

const load = async () => {
  loading.value = true;
  try { models.value = await modelApi.list(); }
  catch (e) { toast.error("加载失败", (e as Error).message); }
  finally { loading.value = false; }
};

const openCreate = () => {
  editing.value = null;
  Object.assign(form, { modelName: "", label: "", baseUrl: "", apiKey: "", inputPrice: "", outputPrice: "" });
  dialogOpen.value = true;
};

const openEdit = (m: UserModelResponse) => {
  editing.value = m;
  Object.assign(form, { modelName: m.modelName, label: m.label || "", baseUrl: m.baseUrl, apiKey: "", inputPrice: String(m.inputPrice ?? ""), outputPrice: String(m.outputPrice ?? "") });
  dialogOpen.value = true;
};

const save = async () => {
  if (saving.value) return;
  if (!form.modelName.trim() || !form.baseUrl.trim()) return toast.error("模型标识与 Base URL 必填");
  if (!editing.value && !form.apiKey.trim()) return toast.error("新建时必须填写 API Key");
  saving.value = true;
  try {
    if (editing.value) {
      await modelApi.update(editing.value.id, {
        modelName: editing.value.modelName, label: form.label.trim() || undefined,
        baseUrl: form.baseUrl.trim(), apiKey: form.apiKey.trim() || undefined,
        inputPrice: form.inputPrice ? Number(form.inputPrice) : 0,
        outputPrice: form.outputPrice ? Number(form.outputPrice) : 0,
      });
      toast.success("已保存");
    } else {
      await modelApi.create({
        modelName: form.modelName.trim(), label: form.label.trim() || undefined,
        baseUrl: form.baseUrl.trim(), apiKey: form.apiKey.trim(),
        inputPrice: form.inputPrice ? Number(form.inputPrice) : 0,
        outputPrice: form.outputPrice ? Number(form.outputPrice) : 0,
      });
      toast.success("模型已创建", "可在 Agent 配置里选择它");
    }
    dialogOpen.value = false;
    await load();
  } catch (e) { toast.error("保存失败", (e as Error).message); }
  finally { saving.value = false; }
};

const remove = async (m: UserModelResponse) => {
  try {
    await confirm({ headline: "删除模型", description: `确定删除「${m.label || m.modelName}」吗？`, confirmText: "删除", cancelText: "取消", icon: "delete--outlined" });
  } catch { return; }
  try { await modelApi.remove(m.id); toast.success("已删除"); await load(); }
  catch (e) { toast.error("删除失败", (e as Error).message); }
};

onMounted(load);
</script>

<style scoped>
.m3-input {
  width: 100%;
  border-radius: 12px;
  border: 1px solid rgb(var(--mdui-color-outline-variant));
  background: rgb(var(--mdui-color-surface-container));
  padding: 10px 12px;
  font-size: 14px;
  color: rgb(var(--mdui-color-on-surface));
  outline: none;
}
.m3-input:focus {
  border-color: rgb(var(--mdui-color-primary));
}
</style>
