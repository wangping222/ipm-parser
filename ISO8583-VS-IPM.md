# MasterCard 报文对比：IPM 清算 vs ISO 8583 授权

## 1. 总览

| 维度 | IPM 清算 (Clearing) | ISO 8583 授权 (Authorization) |
|------|---------------------|-------------------------------|
| **场景** | 日终/批量清算 (T+1) | 实时在线授权 |
| **传输方式** | SFTP 拉取 | TCP 长连接推送 |
| **数据流向** | MasterCard → 收单行 | 收单行 ↔ MasterCard (双向) |
| **格式** | 定长文本行 (Fixed-Width) | 二进制 + 位图 (Bitmap) |
| **行边界** | 换行符分割 | 2字节长度头 (big-endian) |
| **字段标识** | 按字符位置截取 | 按位图 (bitmap) 动态标识 |
| **字段存在性** | 所有字段固定存在 | 由位图按需标识 |
| **报文大小** | 固定 (70 / 108 / 491 chars) | 可变长 (视位图而定) |
| **标准** | MasterCard 专有格式 | ISO 8583 国际标准 |
| **典型 MTI** | Record Type (1000/1001/...) | MTI (0110/0210/0120/...) |

---

## 2. 报文结构对比

### 2.1 IPM 清算 — 定长文本

```
每行 = 固定宽度字符，用换行符分隔

1000  File Header        ( 70 chars)  ← 每行固定长度
1001  Clearing Record    (491 chars)  ← 不看位图，直接按位置取
1002  Merchant Info      (491 chars)
1006  Transaction Detail (491 chars)
9999  File Trailer       (108 chars)
```

**解析方式**: 按位置 `substring(from, len)` 直接截取

```java
// 定长 — 位置固定，傻瓜式
String ica = line.substring(4, 12);        // pos 4, len 8
String arn = line.substring(56, 72);        // pos 56, len 16
```

### 2.2 ISO 8583 授权 — 二进制 + 位图

```
每条消息 = [2字节长度] [4字节 MTI] [8/16字节位图] [各数据字段...]

0110  ← 4 位 MTI (授权请求)
  │
  ▼
70 00 00 00 00 00 00 00   ← 8字节 Primary Bitmap (64位)
││
│└─ field  1: 0=不存在
└── field  2: 1=存在 → 去后面取 DE 2 (主账号 PAN)
```

**解析方式**: 先读位图，再按存在的字段顺序取

```java
// 位图 — 先看有没有，再取
BitSet bitmap = parseBitmap(bytes);   // 64-bit or 128-bit
if (bitmap.get(2)) {  // field 2 (PAN) 存在
    String pan = readField(bytes, offset, FIELD_2_FORMAT);
}
```

---

## 3. 字段定位方式

### IPM — 按位置 (Position-based)

```
Record 1001, 491 chars:
┌────┬──────────┬───────────┬──────────┬────────────────┬─────┐
│  4 │    26    │    56     │    171   │      199       │ ... │
│ICA │ BSA Level│    ARN    │Amt Sign  │      PAN       │     │
│8B  │   5B     │   16B     │   1B     │      16B       │     │
└────┴──────────┴───────────┴──────────┴────────────────┴─────┘
位置和长度在 spec 中写死，无论字段是否有值都占位。
```

### ISO 8583 — 按位图 (Bitmap-based)

```
                           Primary Bitmap (64 bits)
                    ┌──────────────────────────────────┐
                    1  2  3  4  5  6  7  8  ...   64
                    ├──┼──┼──┼──┼──┼──┼──┼──┼     ┌──┤
MTI │ Bitmap │      │1 │0 │1 │0 │0 │1 │0 │0 │ ... │0 │
0110│70 00.. │      └┬─┘  └┬─┘  └┬─┘              └──┘
 4B │  8B    │       │      │      │
    │        │       ▼      ▼      ▼
    │        │    [DE 1] [DE 3] [DE 6]  ← 仅 3 个字段，不是 128 个
    │        │
    │        │  bit 1 = 1 (secondary bitmap 存在) → 再读 8 字节 Extended Bitmap
    │        └────────────────────────────────────────────────────────────→
    │
    └── 消息体从第 13 字节开始，按位图指示顺序排列各 DE
```

**关键差异**：
- IPM 一个 1001 记录永远 491 字符，空字段也占位
- ISO 8583 只有位图标记为 1 的字段才出现在报文体中，省带宽

---

## 4. 金额编码对比

### IPM — ASCII 文本，隐式小数

```
Record 1001 pos 172 (26 chars):
  原始: 000000003510 000000000000 00
        └12-char amt┘ └12-char┘ └pad┘
  结算金额: "3510" → ÷1000 = $3.510

Record 1006 pos 64 (32 chars):
  原始: 000001 0000000000351 0000000000351
        └cnt─┘ └─13 billing──┘ └─13 settle──┘
  账单金额: "351" → ÷100 = $3.51
```

### ISO 8583 — BCD 或 ASCII 数字

```
DE 4 (Amount, Transaction):
  格式: n12 (12位数字)
  原始: 000000003510
  隐式小数: 根据 DE 49 (Currency Code) 确定，通常是 ISO 4217 小数位
  如 USD → 2 小数位 → 000000003510 → $35.10
  如 JPY → 0 小数位 → 000000003510 → ¥3510

DE 6 (Amount, Cardholder Billing):
  同理，由 DE 51 (Currency Code, Cardholder Billing) 决定小数位
```

**关键差异**：
- IPM 隐式小数位是固定的（1001=3位, 1006=2位）
- ISO 8583 小数位由币种决定（USD=2, JPY=0, BHD=3 等），需要查 ISO 4217

---

## 5. Record Type vs MTI

### IPM Record Type (4位数字)

| Record Type | 含义 | 行宽 |
|-------------|------|------|
| 1000 | File Header | 70 |
| 1001 | Clearing Record (核心) | 491 |
| 1002 | Merchant Info | 491 |
| 1003 | Cardholder Info | 491 |
| 1004 | Address Info | 491 |
| 1005 | Additional Info | 491 |
| 1006 | Transaction Detail | 491 |
| 1014 | Adjustment Detail | 491 |
| 2001 | Financial Summary | 491 |
| 3006 | Transaction Trailer | 491 |
| 9999 | File Trailer | 108 |

### ISO 8583 MTI (4位数字)

| MTI | 版本 | 含义 | 方向 |
|-----|------|------|------|
| 0100 | 1987 | Authorization Request | 收单行 → 发卡行 |
| 0110 | 1987 | Authorization Response | 发卡行 → 收单行 |
| 0120 | 1987 | Authorization Advice | 收单行 → 发卡行 |
| 0130 | 1987 | Authorization Advice Response | 发卡行 → 收单行 |
| 0200 | 1987 | Financial Request | 收单行 → 发卡行 |
| 0210 | 1987 | Financial Response | 发卡行 → 收单行 |
| 0220 | 1987 | Financial Advice | 收单行 → 发卡行 |
| 0230 | 1987 | Financial Advice Response | 发卡行 → 收单行 |
| 0400 | 1987 | Reversal Request | 收单行 → 发卡行 |
| 0410 | 1987 | Reversal Response | 发卡行 → 收单行 |
| 0800 | 1987 | Network Management | 双向 |
| 0810 | 1987 | Network Management Response | 双向 |

MTI 各位含义:
```
M T I
│ │ └── 0xxx = 请求, 1xxx = 应答
│ └──── 01xx = 授权, 02xx = 金融, 04xx = 冲正, 08xx = 网管
└────── 0xxx = 1987版, 1xxx = 1993版, 2xxx = 2003版
```

---

## 6. 通信协议对比

### IPM 清算 — SFTP 拉取

```
┌─────────┐       ┌──────────┐       ┌─────────┐
│  MasterCard  │──SFTP──▶│  SFTP    │──轮询──▶│  解析器  │
│  结算系统    │  push    │  Server  │  cron   │         │
└─────────┘       └──────────┘       └─────────┘

特点:
  - 定时任务轮询 SFTP (如每天凌晨 2 点)
  - 文件级完整性: 文件到齐后才开始处理
  - 失败可重试: 文件还在，重新解析即可
  - 无实时性要求
```

### ISO 8583 授权 — TCP 推送

```
┌─────────┐       ┌──────────┐       ┌──────────┐       ┌─────────┐
│  MasterCard  │──TCP──▶│  Netty   │──ISO──▶│  8583    │──▶│ 业务处理 │
│  授权网络   │  push    │  Server  │  Decode │  Parser  │   │ (DB/缓存) │
└─────────┘       └──────────┘       └──────────┘       └─────────┘
                       │
                       ├─ 心跳: 0800/0810 每 N 分钟
                       ├─ 重连: 断线自动重连 + 消息去重
                       └─ MAC: 每条消息带签名验证

特点:
  - TCP 长连接，7×24 在线
  - 消息级处理: 来一条处理一条
  - 延迟敏感: 超时 30-60 秒未应答即视为失败
  - 需要应答: 收到 0100 必须回 0110
```

---

## 7. Data Element 映射 (IPM 字段 ↔ ISO 8583 DE)

同一个业务含义在两个体系中的位置：

| 业务含义 | IPM 清算 (Record 1001) | ISO 8583 授权 |
|----------|------------------------|---------------|
| 主账号 (PAN) | pos 199, len 16 | DE 2 (n..19, LLVAR) |
| 交易金额 | pos 172, len 26 (12+12+2) | DE 4 (n12) |
| 结算金额 | pos 172 后12位 | DE 5 (n12) |
| 卡中心账单金额 | 1006 pos 70 | DE 6 (n12) |
| 交易日期时间 | pos 73, len 12 | DE 7 (n10, MMDDhhmmss) + DE 12 (n6, hhmmss) |
| 收单方参考号 (ARN) | pos 56, len 16 | DE 37 (an12) |
| 交易码 | pos 54, len 2 | DE 3 (n6, Processing Code) |
| 授权码 | pos 237, len 8 | DE 38 (an6) |
| 商户名称 | Record 1002 pos 6 | DE 43 (ans40) |
| 商户国家 | Record 1002 pos 71 | DE 49 或从 Acquirer ID 推导 |
| 币种 | pos 447, len 3 | DE 49 (n3, ISO 4217) |
| Card Brand | pos 215, len 2 | 从 PAN BIN 推导 或 DE x |
| 金额符号 | pos 171, len 1 (F/C=正, D=负) | DE 4 本身不带符号，退款通过 MTI 区分 |

---

## 8. 代码架构对比

### IPM 清算解析器

```java
// 读文件，按行分割，看前4位，分发给对应 Parser
public ClearingFile parse(File file) {
    try (BufferedReader br = new BufferedReader(new FileReader(file))) {
        String line;
        while ((line = br.readLine()) != null) {
            String type = line.substring(0, 4);
            switch (type) {
                case "1000": result.setHeader(FileHeader.parse(line)); break;
                case "1001": startTransaction(ClearingRecord.parse(line)); break;
                case "1002": currentTxn.setMerchant(MerchantInfo.parse(line)); break;
                // ...
            }
        }
    }
}
```

### ISO 8583 TCP 接收器

```java
// Netty Pipeline: 字节流 → 长度解码 → ISO 8583 解码 → 业务处理
public class IpcChannelInitializer extends ChannelInitializer<SocketChannel> {
    @Override
    protected void initChannel(SocketChannel ch) {
        ch.pipeline()
            .addLast(new LengthFieldBasedFrameDecoder(4096, 0, 2, 0, 2))
            .addLast(new Iso8583Decoder())     // 二进制 → IsoMessage
            .addLast(new Iso8583Encoder())     // IsoMessage → 二进制 (应答)
            .addLast(new AuthorizationHandler()); // 业务逻辑
    }
}
```

---

## 9. 汇总决策矩阵

| 问题 | IPM 清算 | ISO 8583 |
|------|----------|----------|
| 如何知道字段在哪？ | 查位置偏移表 | 读位图 + 查字段格式字典 |
| 如何知道字段多长？ | 写死在代码里 | 查字段格式字典 (n12, an40, LLVAR...) |
| 如何知道消息多长？ | 行宽固定，读完整行 | 读 2 字节长度头 |
| 如何处理金额？ | 去前导零 + 固定隐式小数 | BCD/ASCII + 查币种小数位 |
| 容错怎么做？ | 文件级别重试 | 消息级别重试 + 幂等去重 |

---

## 10. 实现建议

### 依赖选择

```xml
<!-- ISO 8583 解析: jPOS (业界标准) -->
<dependency>
    <groupId>org.jpos</groupId>
    <artifactId>jpos</artifactId>
    <version>3.1.0</version>
</dependency>

<!-- TCP 框架: Netty (高性能) -->
<dependency>
    <groupId>io.netty</groupId>
    <artifactId>netty-all</artifactId>
    <version>4.1.118.Final</version>
</dependency>
```

### 最小化实现路径

1. **确认 spec**: 拿到 MasterCard 给你的 ISO 8583 规格书（字段字典 + 哪些 DE 会推送）
2. **搭建 TCP Server**: Netty + LengthFieldBasedFrameDecoder 接收消息
3. **ISO 8583 解析**: jPOS GenericPackager 或 GenericPackager 按 spec 配置字段格式
4. **业务处理**: 收到消息 → 解析 → 存库 → 必要时回执
5. **运维保障**: 心跳 (0800/0810)、重连、MAC 校验、日志

---

## 11. 数据流全景图

```
                         MasterCard 网络
                              │
              ┌───────────────┼───────────────┐
              │                               │
        实时 / TCP                        批量 / SFTP
    (ISO 8583 授权)                    (IPM 清算文件)
              │                               │
              ▼                               ▼
    ┌─────────────────┐            ┌─────────────────┐
    │  TCP Server     │            │  定时任务 Cron   │
    │  (Netty, 7×24)  │            │  (每天凌晨)      │
    └────────┬────────┘            └────────┬────────┘
             │                              │
             ▼                              ▼
    ┌─────────────────┐            ┌─────────────────┐
    │  ISO 8583 解码  │            │  定长文本解析    │
    │  (jPOS/custom)  │            │  (已完成)        │
    └────────┬────────┘            └────────┬────────┘
             │                              │
             ▼                              ▼
    ┌─────────────────┐            ┌─────────────────┐
    │  授权交易表      │◄──对账────│  清算交易表      │
    │  (实时入库)     │            │  (批量入库)     │
    └─────────────────┘            └─────────────────┘
```
