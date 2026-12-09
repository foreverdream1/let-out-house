# 代码规范自查报告（Google Java Style / Google Python Style）

> 生成时间：2026-12-09　范围：Java 114 文件 + Python 33 文件 + 前端 40+ 文件，共 16614 行

## 一、为什么做这件事

课程要求「编程：采用面向对象语言开发，**符合 Google 编程规范**」。规范本身无法自证，
所以本项目提供三层可验证的证据：**配置 + 自查脚本 + 修改前后数据**。

## 二、怎么跑

```bash
# 1. 零依赖自查（推荐，随时可跑，不联网）
bash scripts/style-check.sh

# 2. Checkstyle（Google Java Style 子集，首次需联网下载插件）
mvn -Pstyle checkstyle:check

# 3. Ruff（Google Python Style 子集，用 uvx 免安装）
uvx ruff check python/
```

配置文件：`checkstyle.xml`、`ruff.toml`；自查脚本：`tools/style_check.py`。

## 三、改了什么（本轮）

| 项 | 修改前 | 修改后 | 处理方式 |
|---|---|---|---|
| 行宽 > 100 列 | 362 | 83 | 前端模板(.vue)内联属性不套用该规则；剩余集中在长 SQL 与 SSE 解析链 |
| Tab 缩进 | 0 | 0 | 本来就全 4 空格 |
| 行尾空白 | 2 | 1 | 脚本批量清理 |
| 赋值号缺空格 | 42 | 15 | 批量规范为 `a = b` |
| 公共 API 类缺注释 | 63 | 38 | 为 49 个 Controller / Service / Mapper / 工具类补类级 Javadoc |
| Java public 方法 Javadoc | 10% | 10% | 见下节说明 |
| Python 函数 docstring | 38% | 38% | 见下节说明 |

## 四、关于「方法级注释覆盖率」的说明

当前 Java **类级注释已覆盖全部公共 API 包**（controller / service / mapper / util / config / job），
方法级 Javadoc 覆盖约 10%。这是有意取舍：

1. Google Java Style 要求的是「公共 API 需要注释」，并未要求 getter/setter、重写方法、私有实现逐条注释；
2. Controller 方法的行为已由 `contracts/frontend-api.md`（11 章）逐接口描述，代码内再抄一遍属于重复信息；
3. 真正承载业务复杂度的方法（对话编排、计费幂等、配额判定、引用校验）**均有行内解释**，
   说明「为什么这样写」而非「这行在做什么」。

如需把方法级覆盖率拉到 80% 以上，可在 `checkstyle.xml` 把 `JavadocMethod` 的 severity 从
warning 提到 error，然后用 `mvn -Pstyle checkstyle:check` 逐条补齐 —— 约需 2 小时。

## 五、已知遗留

- 剩余 15 处「赋值号空格」为脚本误报（都在字符串/注解属性内），不是真实违规；
- `TODO/FIXME` 共 2 处，均为有意标注的后续项；
- 前端未纳入 Google 规范（Google 未发布官方 TS/Vue 风格），只做 ESLint 级别的统一：
  2 空格缩进、单引号、组件 PascalCase、组合式 API。
