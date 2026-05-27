# SyncEditor 项目文档

# 一、项目名称

SyncEditor —— 基于 Java 的局域网共享协同编辑系统

---

# 二、项目背景

在团队协作、实验室共享与课堂讨论场景中，多个用户常常需要共同编辑同一份文档，并实时查看其他成员的修改内容。

传统文件共享方式通常需要：

* 手动传输文件
* 反复覆盖版本
* 缺少实时同步

因此，本项目设计并实现一个：

> “基于 Java Socket 的局域网协同编辑系统”

实现：

* 多客户端连接
* 实时文本同步
* 编辑权控制
* 图片共享预览
* Word 文档导入导出

系统采用：

* Java Swing 图形界面
* Socket 网络通信
* 多线程并发处理
* C/S（客户端/服务端）架构

---

# 三、项目目标

实现一个支持局域网多人协同工作的共享编辑平台。

---

# 四、核心功能

# 1. 多客户端连接

功能：

* 多个用户同时连接服务器
* 输入用户名加入协同空间
* 服务端维护在线用户列表

技术：

* ServerSocket
* Socket
* 多线程 ClientHandler

---

# 2. 共享文本编辑

功能：

* 所有客户端共享同一个文本文档
* 编辑者输入内容后实时同步
* 其他客户端自动更新内容

实现方式：

* JTextArea
* DocumentListener
* 文本广播同步

同步策略：

> 全文同步（Full Text Sync）

即：

```text id="ig99yf"
TEXT_UPDATE|全文内容
```

而不是字符级同步。

---

# 3. 编辑锁机制

功能：

* 同一时间只允许一个用户编辑
* 其他用户进入只读模式

原因：

避免多人同时编辑造成：

* 文本冲突
* 内容覆盖
* 光标错乱

工作流程：

```text id="gkr7ih"
申请编辑
↓
服务器分配编辑权
↓
其他客户端只读
↓
编辑结束后释放锁
```

---

# 4. 在线用户列表

功能：

* 实时显示当前在线用户

实现：

服务端维护：

```java id="t0w5sy"
Set<String> onlineUsers
```

服务器广播：

```text id="m3t23z"
USER_LIST|Alice,Bob,Carol
```

客户端更新 JList。

---

# 5. 图片共享预览

功能：

* 上传图片
* 所有客户端自动同步显示

支持格式：

* png
* jpg
* jpeg

实现方式：

* FileInputStream
* byte[]
* ImageIcon
* JLabel

流程：

```text id="0a38l6"
上传图片
↓
服务器转发
↓
客户端显示预览
```

---

# 6. docx 导入导出

功能：

* 打开 Word 文档
* 导入文本到编辑器
* 保存编辑内容为 docx 文件

实现库：

Apache POI

官方：
[Apache POI](https://poi.apache.org/?utm_source=chatgpt.com)

实现方式：

## 导入

```java id="w57ru4"
XWPFDocument
```

读取：

```java id="rcey1m"
Paragraphs
```

提取纯文本。

---

## 导出

将 JTextArea 内容：

```text id="ejmv7y"
写入新的 docx 文件
```

---

# 五、系统架构设计

系统采用：

# C/S 架构

```text id="m8d50v"
                ┌────────────────┐
                │     Server     │
                │ 文档同步与管理中心 │
                └──────┬─────────┘
                       │
        ┌──────────────┼──────────────┐
        │              │              │
   ┌────▼────┐   ┌────▼────┐   ┌────▼────┐
   │ Client A│   │ Client B│   │ Client C│
   └─────────┘   └─────────┘   └─────────┘
```

---

# 六、技术栈

| 模块     | 技术               |
| ------ | ---------------- |
| GUI    | Java Swing       |
| 网络通信   | Socket           |
| 服务端    | ServerSocket     |
| 多线程    | Thread           |
| 文本监听   | DocumentListener |
| Word文档 | Apache POI       |
| 图片处理   | ImageIO          |
| 文件IO   | Java IO          |

---

# 七、GUI 界面设计

```text id="cbvkf7"
------------------------------------------------
| 文档：shared.txt                             |
------------------------------------------------
| 在线用户                                      |
| Alice                                         |
| Bob                                           |
| Carol                                         |
------------------------------------------------
|                                                |
|                JTextArea                       |
|                                                |
|                                                |
------------------------------------------------
| [申请编辑] [结束编辑] [导入docx] [导出docx]   |
------------------------------------------------
| 状态：Alice 正在编辑...                       |
------------------------------------------------
| 图片预览区                                     |
|                                                |
------------------------------------------------
```

---

# 八、通信协议设计

协议格式：

```text id="6fqqvq"
COMMAND|DATA
```

---

# 协议列表

## 登录

```text id="pf5et9"
LOGIN|Alice
```

---

## 文本同步

```text id="m7mz0d"
TEXT_UPDATE|全文内容
```

---

## 编辑锁申请

```text id="s59oxj"
LOCK_REQUEST|Alice
```

---

## 释放编辑锁

```text id="1bbk3w"
LOCK_RELEASE
```

---

## 在线用户同步

```text id="y0pckr"
USER_LIST|Alice,Bob,Carol
```

---

## 图片同步

```text id="rmh7jm"
IMAGE_UPLOAD|文件名|图片数据
```

---

# 九、关键问题与解决方案

# 1. 文本同步死循环

问题：

```text id="l5lslm"
收到服务器更新
↓
setText()
↓
触发监听器
↓
再次发送更新
```

解决：

客户端增加：

```java id="mdd4w5"
boolean isRemoteUpdating
```

控制同步状态。

---

# 2. 多人同时编辑冲突

解决：

采用：

# 编辑锁机制

同一时间仅允许一个用户编辑。

---

# 十、项目目录结构

```text id="vrg1r2"
SyncEditor/
│
├── server/
│   ├── ServerMain.java
│   ├── ClientHandler.java
│   ├── DocumentManager.java
│
├── client/
│   ├── ClientMain.java
│   ├── ClientConnection.java
│   ├── EditorFrame.java
│   ├── ImagePanel.java
│
├── common/
│   ├── MessageType.java
│   ├── ProtocolUtil.java
│
├── lib/
│   └── poi.jar
│
└── README.md
```

---

# 十一、项目亮点

# 1. 实时协同编辑

实现多人共享文档同步。

---

# 2. 编辑锁机制

避免并发冲突。

---

# 3. GUI 图形界面

提供完整可视化操作。

---

# 4. 图片共享

支持实时图片同步与预览。

---

# 5. Word 文档支持

支持 docx 导入导出。

---

# 6. 多线程服务器

支持多个客户端同时在线。

---

# 十二、项目不足

由于课程设计复杂度限制：

当前系统：

* 不支持真正多人同时编辑
* 不支持 OT/CRDT 算法
* 不支持富文本协同

采用：

> “单编辑者 + 多观察者”

简化模型。

---

# 十三、未来可扩展方向

* 多文档房间
* Markdown 支持
* 自动保存
* 富文本编辑
* 数据库存储
* 云端部署
* 真正协同算法

---

# SyncEditor Code Plan（给 Codex / Cursor）

# Phase 1：项目初始化

目标：

创建基础工程结构。

任务：

1. 创建：

   * server
   * client
   * common

2. 配置：

   * Swing
   * Apache POI

3. 创建基础类：

   * ServerMain
   * ClientMain

完成标准：

* 工程可运行

---

# Phase 2：Socket 通信

目标：

实现客户端连接服务器。

任务：

1. 编写 ServerSocket 服务端
2. 实现 ClientHandler 多线程
3. 客户端建立 Socket 连接
4. 实现基础消息发送

完成标准：

* 多客户端成功连接
* 能广播消息

---

# Phase 3：GUI 界面

目标：

完成 Swing 主界面。

任务：

1. 创建 EditorFrame
2. 添加：

   * JTextArea
   * 用户列表
   * 图片区域
   * 按钮区

完成标准：

* GUI 正常显示

---

# Phase 4：共享文本同步

目标：

实现实时同步。

任务：

1. 为 JTextArea 添加：

   ```java
   DocumentListener
   ```

2. 文本变化时发送：

   ```text
   TEXT_UPDATE
   ```

3. 服务端广播文本

4. 客户端更新文本

完成标准：

* 所有客户端同步文本

---

# Phase 5：解决同步循环

目标：

避免 setText 死循环。

任务：

1. 添加：

   ```java
   boolean isRemoteUpdating
   ```

2. 更新时关闭发送监听

完成标准：

* 不再无限广播

---

# Phase 6：编辑锁机制

目标：

实现单编辑者模式。

任务：

1. 服务端维护：

   ```java
   currentEditor
   ```

2. 实现：

   * LOCK_REQUEST
   * LOCK_RELEASE

3. 非编辑者：

   ```java
   setEditable(false)
   ```

完成标准：

* 同时只能一个人编辑

---

# Phase 7：在线用户

目标：

实时显示用户列表。

任务：

1. 服务端维护在线用户集合
2. 广播 USER_LIST
3. 客户端更新 JList

完成标准：

* 用户列表实时刷新

---

# Phase 8：图片共享预览

目标：

实现图片同步。

任务：

1. 文件选择器
2. 图片转 byte[]
3. Socket 发送
4. JLabel 显示图片

完成标准：

* 图片可同步显示

---

# Phase 9：docx 导入导出

目标：

支持 Word 文件。

任务：

1. 使用 Apache POI 读取 docx
2. 导入 JTextArea
3. 导出 docx

完成标准：

* 成功打开与保存 docx

