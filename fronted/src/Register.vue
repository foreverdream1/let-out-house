<template>
  <div class="relative flex min-h-dvh w-full overflow-hidden bg-surface text-on-surface">
    <!-- 背景点阵（跟随主题色，与登录页一致） -->
    <div class="absolute inset-0 z-0">
      <DotField
        :dot-radius="1.5"
        :dot-spacing="14"
        :bulge-strength="67"
        :glow-radius="160"
        :sparkle="false"
        :wave-amplitude="0"
        :cursor-radius="500"
        :cursor-force="0.1"
        bulge-only
        :gradient-from="palette['outline-variant']"
        :gradient-to="palette.primary"
        :glow-color="palette.surface"
      />
    </div>
    <div
      class="pointer-events-none absolute inset-0 z-0 bg-[radial-gradient(ellipse_at_center,transparent_0%,rgb(var(--mdui-color-surface))_80%)]"
    />

    <mdui-button-icon
      class="absolute right-3 top-[max(0.75rem,env(safe-area-inset-top))] z-20"
      :icon="isDark ? 'light_mode--outlined' : 'dark_mode--outlined'"
      @click="setMode(isDark ? 'light' : 'dark')"
    ></mdui-button-icon>

    <div
      class="relative z-10 mx-auto grid w-full max-w-6xl grid-cols-1 items-center gap-6 px-5 py-10 sm:px-8 md:grid-cols-2 md:gap-12 lg:px-12"
    >
      <!-- 品牌区 -->
      <section class="flex flex-col items-center text-center md:items-start md:text-left">
        <div class="relative h-[120px] w-[200px] sm:h-[160px] sm:w-[240px] md:h-[220px] md:w-[300px]">
          <ElectricLogo
            :src="logo"
            :color="palette.primary"
            :glow-color="palette.tertiary"
            :scale="0.7"
            :intensity="1"
            :glow="1"
            :thickness="1.5"
            :strands="4"
            :bend="0.6"
            :crackle="1.5"
            :arcs="1"
            :flicker="0.6"
            :fill="0"
            :speed="2.5"
            interactive
            :cursor-intensity="0.75"
            :cursor-radius="100"
            :theme="isDark ? 'dark' : 'light'"
          />
        </div>
        <GradientText
          :colors="[palette.primary, palette.tertiary, palette.secondary]"
          :animation-speed="6"
          class-name="!mx-0 !rounded-none !cursor-default text-3xl sm:text-4xl lg:text-5xl font-bold tracking-tight"
        >Let Out House</GradientText>
        <ShinyText
          text="创建账号，开始管理你的 Agent 与知识库"
          :speed="3"
          :color="palette['on-surface-variant']"
          :shine-color="palette['on-surface']"
          class-name="mt-3 text-sm sm:text-base"
        />
      </section>

      <!-- 注册卡片 -->
      <section
        class="mx-auto w-full max-w-md rounded-[28px] border border-outline-variant/40 bg-surface-container/80 [--mdui-color-background:var(--mdui-color-surface-container)] p-6 shadow-2xl shadow-black/20 backdrop-blur-xl sm:p-8"
      >
        <h1 class="text-2xl font-semibold text-on-surface">创建账号</h1>
        <p class="mt-1 text-sm text-on-surface-variant">填写以下信息完成注册</p>

        <form class="mt-6 flex flex-col gap-4" @submit.prevent="register">
          <mdui-text-field
            variant="outlined"
            label="用户名"
            icon="person--outlined"
            autocomplete="username"
            :value="username"
            @input="username = $event.target.value"
          ></mdui-text-field>

          <mdui-text-field
            variant="outlined"
            label="昵称（选填）"
            icon="badge--outlined"
            :value="realName"
            @input="realName = $event.target.value"
          ></mdui-text-field>

          <mdui-text-field
            variant="outlined"
            label="密码"
            type="password"
            toggle-password
            icon="lock--outlined"
            autocomplete="new-password"
            helper="至少 8 位"
            :value="password"
            @input="password = $event.target.value"
          ></mdui-text-field>

          <mdui-text-field
            variant="outlined"
            label="确认密码"
            type="password"
            toggle-password
            icon="lock_reset--outlined"
            autocomplete="new-password"
            :value="password2"
            @input="password2 = $event.target.value"
            @keydown.enter="register"
          ></mdui-text-field>

          <mdui-button type="submit" full-width :loading="loading" class="mt-2 h-12">注册并登录</mdui-button>
        </form>

        <div class="mt-5 flex items-center justify-center gap-1 text-sm text-on-surface-variant">
          <span>已有账号？</span>
          <a class="font-medium text-primary hover:underline" href="#" @click.prevent="router.push('/login')">去登录</a>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from "vue";
import axios from "axios";
import { useRouter } from "vue-router";
import ElectricLogo from "./components/ElectricLogo.vue";
import DotField from "./components/DotField.vue";
import GradientText from "./components/GradientText.vue";
import ShinyText from "./components/ShinyText.vue";
import logo from "./assets/logo.svg";
import { toast } from "./composables/useToast";
import { useTheme } from "./composables/useTheme";

const router = useRouter();
const { palette, isDark, setMode } = useTheme();

const username = ref("");
const realName = ref("");
const password = ref("");
const password2 = ref("");
const loading = ref(false);

const register = async () => {
  if (loading.value) return;
  if (!username.value.trim()) {
    toast.error("请输入用户名");
    return;
  }
  if (password.value.length < 8) {
    toast.error("密码至少 8 位");
    return;
  }
  if (password.value !== password2.value) {
    toast.error("两次输入的密码不一致");
    return;
  }

  loading.value = true;
  try {
    const res = await axios.post("/api/auth/register", {
      tenantCode: "platform",
      username: username.value.trim(),
      password: password.value,
      realName: realName.value.trim() || undefined,
    });

    const body = res.data;
    if (body.code === 0 && body.data?.token) {
      localStorage.setItem("token", body.data.token);
      localStorage.setItem("user", JSON.stringify(body.data));
      localStorage.setItem("isLogin", "true");
      toast.success("注册成功", body.data.nickname || body.data.username);
      router.replace("/");
    } else {
      toast.error("注册失败", body.msg || "请稍后重试");
    }
  } catch (err) {
    toast.error("注册失败", (err as Error).message);
  } finally {
    loading.value = false;
  }
};
</script>
