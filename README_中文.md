# NCPDP 返利平面文件解析原型 (v04.01)

本项目是一个基于 **Spring Boot 3 + Java 17 + Maven** 的可运行原型，用于通过 Web 界面上传、流式解析、校验并导出 **NCPDP Manufacturer Rebate Utilization Flat File v04.01**（800 字节定长平面文件）。

解析器采用**配置驱动**设计，字段布局完全定义在 YAML 配置文件中。后续扩展至 NCPDP 07.01、00.05 或特定 PBM 变体时，只需新增一份 YAML 布局文件，无需改动解析引擎代码。

---

## 1. 快速启动

### 环境要求
- **JDK 17 或以上**（已兼容 Java 17 / 21）
- **Maven 3.8+**（项目也附带了 Maven Wrapper `./mvnw` / `mvnw.cmd`，如本机未装 Maven 可直接运行）

### 启动步骤
```bash
cd ncpdp-parser-proto
mvn spring-boot:run
```

启动成功后，在浏览器打开：**http://localhost:8080**

### 运行单元测试
```bash
mvn test
```

### 使用示例文件测试
项目 `samples/` 目录提供两份按 v04.01 规格生成的模拟文件（使用 Trividia Health 的模拟 NDC 如 `56151145001`、`56151147002`、`56151014402`，数据纯属虚构）：
- `samples/sample-4.01-clean.txt`：完整合规文件（1 条 HD + 5 条 UD 含 1 条负数冲销记录 + 1 条 TR），校验应为 0 错误、文件尾核对全部一致。
- `samples/sample-4.01.txt`：演示校验功能的含错文件，故意构造了以下 7 处错误：
  - 第 3 行（UD）：`Date Of Service` 为非法日期 `20260230`
  - 第 4 行（UD）：`Data Level=PP` 下缺失必填字段 `Product/Service ID` 与 `Claim Number`
  - 第 5 行（UD）：`Requested Rebate Amount` 包含非法字符 `00000ABC12`
  - 第 6 行（UD）：记录长度为 795 字符（期望 800 字符）
  - 第 7 行（TR）：`Total Record Count` 申报 99 条（实际 7 条）且 `Grand Total Requested Amount` 与明细汇总不符

---

## 2. 项目结构

```text
ncpdp-parser-proto/
├── pom.xml
├── README_中文.md
├── samples/
│   ├── sample-4.01-clean.txt          # 合规模拟样例
│   └── sample-4.01.txt                # 含典型错误的演示样例
└── src/
    ├── main/
    │   ├── java/com/thi/ncpdp/
    │   │   ├── NcpdpParserApplication.java
    │   │   ├── config/                # YAML 布局模型与注册中心
    │   │   │   ├── FormatLayout.java
    │   │   │   ├── RecordTypeDefinition.java
    │   │   │   ├── FieldDefinition.java
    │   │   │   ├── TrailerReconciliationConfig.java
    │   │   │   └── LayoutRegistry.java
    │   │   ├── model/                 # 解析结果、批次汇总、错误模型
    │   │   ├── parser/
    │   │   │   ├── FieldValueParser.java  # 日期/时间/隐含小数/尾置符号/COBOL 覆盖打孔解析
    │   │   │   └── FlatFileParser.java    # 逐行流式解析器与文件尾自动核对
    │   │   ├── service/
    │   │   │   ├── ParseResultStore.java  # 内存结果缓存（供分页预览与导出）
    │   │   │   └── ExportService.java     # Apache POI (.xlsx) 与 CSV 导出
    │   │   └── web/
    │   │       └── ParserController.java  # REST API (/api/formats, /api/parse, /api/results/...)
    │   └── resources/
    │       ├── application.yml
    │       ├── layouts/
    │       │   └── ncpdp-4.01.yaml    # NCPDP 04.01 完整字段布局（HD/UD/US/TR）
    │       └── static/
    │           └── index.html         # 中文 Web 界面（离线可用，无外部 CDN 依赖）
    └── test/
        └── java/com/thi/ncpdp/
            ├── FieldValueParserTest.java
            └── FlatFileParserTest.java
```

---

## 3. YAML 布局配置说明与扩展新格式

布局文件位于 `src/main/resources/layouts/ncpdp-4.01.yaml`，按《NCPDP Manufacturer Rebate Flat File Implementation Guide v04.01 (April 2007)》第 7 章逐字段整理：

| 记录类型 | 说明 | 字段数 | 记录长度 |
| --- | --- | ---: | ---: |
| `HD` | Header Record (7.3.1) | 20 | 800 字节 |
| `UD` | Utilization Detail Record (7.3.2–7.3.5) | 84 | 800 字节 |
| `US` | Utilization Detail State Format (7.3.6–7.3.9) | 84 | 800 字节 |
| `TR` | Trailer Record (7.3.10) | 23 | 800 字节 |

每个字段支持以下属性：
- `name`：NCPDP 标准字段名
- `internalName`：（可选）对照 THI 内部映射表 `字段映射表_MY_GROUPED_MAIN_HEADERS.xlsx` 的内部字段名，导出 Excel 与前端表头会一并显示
- `dataClass`：`T`（Technical）或 `B`（Business）
- `type`：`AN`（文本自动去空格）、`N`（数值）、`DATE`（严格校验 `CCYYMMDD`）、`TIME`（严格校验 `HHMMSS`）
- `start` / `end` / `length`：1-based 起止位置与长度
- `impliedDecimals`：隐含小数位数（如数量为 3 位，返利金额为 2 位，单价为 6 位，费率为 5 位）
- `signed`：是否允许符号（同时兼容 04.01 标准的尾置空格/负号 `b`/`-` 以及主机常用的 COBOL 符号覆盖打孔 `{`, `A–I` 正数 / `}`, `J–R` 负数）
- `usageByDataLevel`：按 `CP / CN / PP / PN` 四种数据级别分别定义 `R / C / S / N/A`，解析器会根据每行明细的 `Data Level` 字段动态套用对应的必填规则

### 如何新增新格式（例如 NCPDP 07.01 或 00.05）
1. 在 `src/main/resources/layouts/` 下新建 `ncpdp-7.01.yaml`（或 `ncpdp-00.05.yaml`），设置唯一的 `formatId`、`recordLength`、`charset`（如 ESI 需要 EBCDIC 可设为 `Cp037` 或 `IBM1047`）以及各记录类型的 `fields`。
2. 重启应用，`LayoutRegistry` 会自动扫描 `classpath*:layouts/*.yaml`，前端下拉框会自动出现新格式。

---

## 4. 规格说明、已知限制与假设

1. **规格来源**：布局完全依据 2007 年 4 月版 NCPDP v04.01 第 7 章 PDF。实际各家 PBM（如 CVS Caremark）下发的文件有时会在个别字段长度、精度或填充字符上与官方标准略有出入，建议后续使用脱敏的真实文件实测并微调 YAML。
2. **原 PDF 规格中的两处细节/勘误**：
   - **HD 记录 Filler 长度**：原 PDF 第 22 页将位置 `235–800` 的 `Filler` 长度印为 `556`（排版笔误），实际 `800 - 235 + 1 = 566`。YAML 中已按实际跨度设为 `566` 以保证 800 字节对齐。
   - **UD 与 US 记录的 `Invoiced Amount 1–5` 小数位差异**：原 PDF 第 25–26 页在 `UD` 记录中将 `Invoiced Amount 1–5` 标为 `99999v999999b`（6 位小数），而在第 29–30 页 `US` 记录中标为 `999999999v99b`（2 位小数）。当前 YAML 严格忠实于 PDF 原文分别配置；若实际 Caremark 文件的 UD 记录使用 2 位小数，只需在 YAML 中将这 5 个字段的 `impliedDecimals` 改为 `2` 即可。
3. **字符集**：04.01 常规文件为 ASCII / UTF-8，前端及 YAML 均已预留编码切换（含 `Cp037` / `IBM1047` EBCDIC）。
4. **原型范围**：当前原型专注「文件解析、格式校验、文件尾核对与 Excel/CSV 导出」，**不包含**返利金额合同计算、数据库持久化与用户登录鉴权；内存缓存最近 20 次解析结果（使用流式 `BufferedReader` 读取与 `SXSSFWorkbook` 流式写 Excel，大文件可直接扩展至入库落盘）。
