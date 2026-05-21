# MasterCard IPM 清算报文解析

## 1. 文件概览

MasterCard IPM (Integrated Product Messages) 清算文件是定长（fixed-width）文本格式，每行以 4 位 Record Type 开头，不同记录类型行宽不同。

| 字段 | 说明 |
|------|------|
| 文件名 | `M-5S0.M-5S0.AC00029.05192026.02171125` |
| Member | QBITECH |
| Activity Code | AC29 |
| 日期 | 2026-05-19 |

文件结构：

```
1000  File Header        ( 70 chars)
  ─── Transaction 1 ───
  1001  Clearing Record     (491 chars)  主清算记录
  2001  Financial Summary   (491 chars)  财务汇总
  1002  Merchant Info       (491 chars)  商户信息
  1003  Cardholder Info     (491 chars)  持卡人
  1004  Address Info        (491 chars)  地址
  1005  Additional Info     (491 chars)  附加信息
  1006  Transaction Detail  (491 chars)  交易金额明细
  3006  Transaction Trailer (491 chars)  交易尾记录
  ─── Transaction 2 ───
  ... (同上结构)
  1014  Adjustment Detail   (491 chars)  调整明细 (可选)
  ─── File Trailer ───
9999  File Trailer       (108 chars)
```

---

## 2. Record Type 详解

### 2.1 1000 — File Header (70 chars)

```
1000000000000M-5S0QBITECH                       260401      260320AC29
```

| 位置 | 长度 | 字段 | 示例 |
|------|------|------|------|
| 0 | 4 | Record Type | `1000` |
| 13 | 5 | File ID | `M-5S0` |
| 18 | 30 | Member Name | `QBITECH` |
| 48 | 6 | Process Date (YYMMDD) | `260401` |
| 60 | 6 | Settlement Date (YYMMDD) | `260320` |
| 66 | 4 | Activity Code | `AC29` |

### 2.2 1001 — Clearing Record (491 chars)

核心清算记录，包含交易的所有关键标识和金额。

```
10014206855M              M-5S0         DI2GF         DC1568400014560660Y...
```

| 位置 | 长度 | 字段 | 示例 |
|------|------|------|------|
| 4 | 8 | ICA | `4206855M` |
| 26 | 5 | BSA Level | `M-5S0` |
| 40 | 5 | Message Type | `DI2GF` |
| 54 | 2 | Transaction Code | `DC` |
| 56 | 16 | ARN (收单方参考号) | `1568400014560660` |
| 73 | 12 | Transaction Date (YYMMDDHHMMSS) | `260318235959` |
| 85 | 6 | Settlement Date | `260320` |
| 113 | 6 | From Date | `260401` |
| 119 | 6 | To Date | `260407` |
| 126 | 17 | SE Number | `60796131000325744` |
| **171** | **1** | **Amount Sign** (F/C=正, D=负) | `F` |
| **172** | **12+12+2** | **结算金额 (见下方)** | — |
| 198 | 1 | Card Present Indicator | `N` |
| 199 | 16 | PAN (卡号) | `5304834611363494` |
| 215 | 2 | Card Brand | `MC` |
| 237 | 8 | Authorization Code | `NKVLMJ78` |
| 447 | 3 | Currency | `UNK` |

### 2.3 金额字段解析规则

#### 1001 结算金额 (pos 172, 26 chars)

**结构**: `12(结算金额) + 12(对账金额) + 2(填充)`，**3 位隐式小数**。

```
原始: 000000003510 000000000000 00
       └── 12 ──┘ └── 12 ──┘ └2┘

结算金额: 000000003510 → 整数 3510 → ÷1000 = 3.510 = $3.51
```

解析代码：

```java
String amt12 = settlementAmount.substring(0, 12);          // "000000003510"
String num = amt12.replaceAll("^0+", "");                  // "3510"
int cut = num.length() - 3;                                // 3 位隐式小数
return num.substring(0, cut) + "." + num.substring(cut);   // "3.510"
```

#### 1006 交易金额 (pos 64, 32 chars)

**结构**: `6(计数前缀) + 13(账单金额) + 13(结算金额)`，**2 位隐式小数**。

```
原始: 000001 0000000000351 0000000000351
       └6─┘ └── 13 ───┘ └── 13 ───┘

账单金额: 0000000000351 → 整数 351 → ÷100 = $3.51
结算金额: 0000000000351 → 整数 351 → ÷100 = $3.51
```

#### 1014 调整金额 (pos 63, 26 chars)

**结构**: `6(计数前缀) + 金额(右对齐)`，**2 位隐式小数**。

```
原始: 000001 000000000000348
       └6─┘ └── 金额 ──┘

金额: 000000000000348 → 整数 348 → ÷100 = $3.48
```

### 金额隐式小数速查

| Record | 金额位置 | 子字段长度 | 隐式小数位 | 公式 |
|--------|---------|-----------|-----------|------|
| 1001 | pos 172 (前12) | 12 | **3 位** | `parseInt(amt) / 1000.0` |
| 1006 | pos 70 (billing) | 13 | **2 位** | `parseInt(amt) / 100.0` |
| 1006 | pos 83 (settle) | 13 | **2 位** | `parseInt(amt) / 100.0` |
| 1014 | pos 69 | 20 (去前缀) | **2 位** | `parseInt(amt) / 100.0` |

### 2.4 1006 — Transaction Detail

| 位置 | 长度 | 字段 | 示例 |
|------|------|------|------|
| 11 | 6 | Processing Code | `DSF999` |
| 29 | 35 | Transaction Description | `OTHER MISCELLANEOUS TRANS` |
| 64 | 32 | Amount Block (6+13+13) | 见金额解析 |

### 2.5 1014 — Adjustment Detail

| 位置 | 长度 | 字段 | 示例 |
|------|------|------|------|
| 11 | 5 | Adjustment Code | `CCA25` |
| 28 | 35 | Adjustment Description | `MISC ADJUSTMENT` |
| 63 | 26 | Adjustment Amount | `000001000000000000348` |

### 2.6 9999 — File Trailer (108 chars)

| 位置 | 长度 | 字段 | 示例 |
|------|------|------|------|
| 13 | 5 | File ID | `M-5S0` |
| 18 | 30 | Member Name | `QBITECH` |
| 71 | 7 | Total Records | `0000002` (2笔交易) |
| 78 | 7 | Total Lines | `0000018` (18行) |

---

## 3. 解析流程图

```
文件 → IpmClearingParser.parse(File)
  │
  ├─ 读第一行 → 1000? → FileHeader.parse()    → result.setHeader()
  │
  ├─ while 还有行:
  │   ├─ 1001 → 开始新 Transaction
  │   │   ClearingRecord.parse(line)
  │   │   ├─ 继续消费后续行:
  │   │   │   ├─ 2001 → FinancialSummary.parse()
  │   │   │   ├─ 1002 → MerchantInfo.parse()
  │   │   │   ├─ 1003 → CardholderInfo.parse()
  │   │   │   ├─ 1004 → AddressInfo.parse()
  │   │   │   ├─ 1005 → AdditionalInfo.parse()
  │   │   │   ├─ 1006 → TransactionDetail.parse()
  │   │   │   ├─ 1014 → AdjustmentDetail.parse()  (可选)
  │   │   │   └─ 3006 → TransactionTrailer.parse()  → 交易结束
  │   │   └─ result.addTransaction(txn)
  │   │
  │   └─ 9999 → FileTrailer.parse() → result.setTrailer()
  │
  └─ return ClearingFile
```

---

## 4. 代码使用

```java
IpmClearingParser parser = new IpmClearingParser();
ClearingFile result = parser.parse(new File("clearing-file.txt"));

// 文件头
result.getHeader().getMemberName();     // "QBITECH"
result.getHeader().getSettlementDate(); // "260320"

// 遍历交易
for (ClearingFile.Transaction txn : result.getTransactions()) {
    ClearingRecord cr = txn.getClearing();
    cr.getArn();                          // 收单方参考号
    cr.getPan();                          // 卡号
    cr.getSettlementAmountAsDecimal();    // "$3.510"
    cr.isCredit();                        // true

    MerchantInfo m = txn.getMerchant();
    m.getMerchantName();                  // "WEIXIN*MEITUAN PLATFOR"

    CardholderInfo c = txn.getCardholder();
    c.getFullName();                      // "EIVY LIANG"

    TransactionDetail d = txn.getDetail();
    d.getBillingAmountAsDecimal();        // "$3.51"
    d.getTransactionDescription();        // "OTHER MISCELLANEOUS TRANS"

    if (txn.getAdjustment() != null) {
        txn.getAdjustment().getAdjustmentAmountAsDecimal(); // "$3.48"
    }
}

// 文件尾
result.getTrailer().getTotalRecords();    // "0000002"
```

---

## 5. 金额符号位

| 符号 | 含义 | 方向 |
|------|------|------|
| `F` | Positive / Credit | 贷记 (正常交易) |
| `C` | Credit | 同 F |
| `D` | Debit | 借记 (退款/冲正) |

通过 `ClearingRecord.isCredit()` 判断，返回 `true` 表示贷记（正常入账）。

---

## 6. 注意事项

1. **定长格式**：Record 1001-3006 每条固定 491 chars，1000 是 70 chars，9999 是 108 chars，不可按分隔符拆分
2. **金额隐式小数**：不同 Record Type 隐式小数位不同（1001 用 3 位，1006/1014 用 2 位），必须按 spec 区分
3. **多币种**：Currency 字段可能为 `UNK` 或 ISO 4217 数字代码（如 `840` = USD）
4. **PAN 掩码**：生产环境应掩码处理卡号，只保留前 6 后 4 位
5. **调整记录**：1014 调整记录不一定每笔交易都有，可能出现在 3006 之后
