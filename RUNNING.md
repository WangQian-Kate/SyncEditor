# SyncEditor 运行说明

SyncEditor 是一个纯 Java 8 的局域网协同编辑原型，当前实现包括：

- Swing 图形化客户端
- Socket 多客户端通讯
- 在线用户列表
- 单编辑者锁，避免多人同时覆盖内容
- 实时文本同步
- Word `.docx` 上传导入到编辑区
- 将当前编辑内容导出为 Word `.docx`

## 编译

```bat
scripts\compile.bat
```

编译产物输出到 `build\classes`。

## 启动服务端

```bat
scripts\run-server.bat
```

默认端口是 `4567`。也可以指定端口：

```bat
scripts\run-server.bat 9000
```

## 启动客户端

```bat
scripts\run-client.bat
```

客户端会弹出连接窗口，填写：

- Server host：服务端 IP，本机测试用 `127.0.0.1`
- Server port：默认 `4567`
- User name：当前用户名

也可以通过命令行传参：

```bat
scripts\run-client.bat 127.0.0.1 4567 Alice
```

## 使用流程

1. 先启动服务端。
2. 启动一个或多个客户端。
3. 客户端点击 `Request Edit` 获取编辑权。
4. 在文本区输入内容，其他客户端会实时看到同步结果。
5. 点击 `Upload Word` 选择 `.docx` 文件，Word 正文会导入并同步给其他客户端。
6. 点击 `Export Word` 可把当前文本导出为 `.docx`。
7. 点击 `Finish Edit` 释放编辑权。

## 常见问题

### 文本框不能输入

这是编辑锁机制的正常表现。客户端刚连接时是只读状态，需要先点击 `Request Edit`。状态栏显示 `You can edit now` 后，文本框才会变成可输入。

如果 `Request Edit` 按钮不可用，通常说明客户端还没有登录成功。请先确认服务端已经启动，并且客户端状态栏显示已连接或已登录。

### 点击按钮提示未连接

先启动服务端：

```bat
scripts\run-server.bat
```

再启动客户端：

```bat
scripts\run-client.bat
```

## 技术说明

网络层没有使用简单的 `COMMAND|DATA` 文本拼接，而是使用长度前缀消息帧，并对字段做 Base64 编码。这样 Word 导入后的长文本、换行、特殊符号都不会破坏协议解析。

Word 支持基于 JDK 标准库读写 `.docx` 的 OpenXML 基础正文内容，不需要外部 jar，适合当前离线环境直接编译运行。
