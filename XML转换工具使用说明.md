# 🔄 数据转换工具

## 📋 功能说明

这个工具可以将AppScan等安全扫描工具导出的文件转换为JSON格式，便于在其他工具中使用或进行数据分析。

### 🎯 支持的文件格式

| 格式 | 扩展名 | 优先级 | 说明 |
|------|--------|--------|------|
| **EXD文件** | `.exd` | ⭐⭐⭐ | AppScan导出的专用格式，优先支持 |
| **XML文件** | `.xml` | ⭐⭐ | 标准XML格式 |
| **其他格式** | `.*` | ⭐ | 任何包含XML结构的文件 |

## 🎯 支持的转换格式

### 输入格式 (XML)

#### 标准格式
```xml
<?xml version="1.0" encoding="utf-16"?>
<request scheme="https" host="10.100.105.138" path="/core/role/data_render"
         port="28443" method="POST" ordinal="485">
    <raw>POST /core/role/data_render?sys_code=itx&amp;acc=shenji HTTP/1.1
Host: 10.100.105.138:28443
Content-Type: application/x-www-form-urlencoded; charset=UTF-8
...
    </raw>
    <parameter name="page" value="1" type="BODY" />
    <parameter name="rows" value="10" type="BODY" />
    <parameter name="sys_code" value="itx" type="QUERY" />
    <response status="200">
        <body value="..." compressedBinaryValue="true" />
    </response>
</request>
```

#### Base64编码格式
```xml
<request scheme="https" host="example.com" path="/api/data" method="POST">
    <raw encoding="base64">UE9TVCAvYXBpL2RhdGEgSFRUUC8xLjENCkhvc3Q6IGV4YW1wbGUuY29tDQpDb250ZW50LVR5cGU6IGFwcGxpY2F0aW9uL2pzb24NCg0KeyJkYXRhIjoidGVzdCJ9</raw>
    <response status="200">
        <body encoding="base64" value="eyJyZXN1bHQiOiJzdWNjZXNzIn0=" />
    </response>
</request>
```

### 输出格式 (JSON)
```json
[
    {
        "id": 1,
        "url": "https://10.100.105.138:28443/core/role/data_render?sys_code=itx&acc=shenji",
        "method": "POST",
        "status": 200,
        "requestHeaders": "POST /core/role/data_render?sys_code=itx&acc=shenji HTTP/1.1\r\nHost: 10.100.105.138:28443\r\nContent-Type: application/x-www-form-urlencoded; charset=UTF-8",
        "requestBody": "page=1&rows=10",
        "responseBody": "{\"data\":{\"acc\":\"shenji\",\"currentTime\":\"2025/06/23 16:10\"}}"
    }
]
```

## 🚀 使用方法

### 方法一：图形界面 (推荐)

1. **运行GUI程序**
   ```bash
   java -cp burpsuite-tool.jar burp.utils.XmlConverterGUI
   ```

2. **操作步骤**
   - 点击"浏览"选择输入文件（优先显示EXD文件）
   - 系统自动设置输出JSON文件路径
   - 点击"开始转换"
   - 查看转换日志和结果

3. **文件选择器特性**
   - **默认过滤器**: EXD文件 (*.exd)
   - **备选过滤器**: XML文件 (*.xml)、所有XML格式、所有文件
   - **智能输出**: 自动将输出文件扩展名设置为 `.json`

### 方法二：命令行

```bash
java -cp burpsuite-tool.jar burp.utils.XmlToJsonConverter input.exd output.json
```

**参数说明**:
- `input.exd` - 输入文件路径（支持.exd、.xml等格式）
- `output.json` - 输出的JSON文件路径

**示例**:
```bash
# EXD文件转换
java -cp burpsuite-tool.jar burp.utils.XmlToJsonConverter scan_results.exd results.json

# XML文件转换
java -cp burpsuite-tool.jar burp.utils.XmlToJsonConverter requests.xml requests.json
```

## 🔧 转换特性

### ✅ 支持的功能

1. **完整URL重建**
   - 自动组合scheme、host、port、path
   - 智能处理默认端口（80/443）
   - 提取查询参数并重建查询字符串

2. **请求信息提取**
   - HTTP方法 (GET/POST/PUT/DELETE等)
   - 请求头完整信息
   - 请求体参数

3. **响应信息处理**
   - HTTP状态码
   - 响应体内容
   - 压缩数据自动解压

4. **数据格式处理**
   - **智能编码检测** - 自动识别Base64编码的raw内容
   - **多重解码支持** - Base64 + ZIP/GZIP双重解码
   - **编码属性识别** - 支持 `encoding="base64"` 属性
   - **UTF-8编码确保** - 中文内容正常显示

### 🎯 智能处理

1. **参数分类处理**
   - QUERY参数 → URL查询字符串
   - BODY参数 → 请求体
   - HEADER参数 → 请求头

2. **响应体智能解析**
   - 自动检测压缩格式
   - Base64解码
   - ZIP解压缩
   - 错误处理和降级

3. **编码处理**
   - 自动处理UTF-8/UTF-16编码
   - 特殊字符转义
   - 中文内容正确显示

## 📊 转换示例

### 示例1：标准格式转换
#### 输入XML片段
```xml
<request scheme="https" host="example.com" path="/api/users" port="443" method="GET">
    <parameter name="page" value="1" type="QUERY" />
    <parameter name="size" value="10" type="QUERY" />
    <response status="200">
        <body value="eyJkYXRhIjpbeyJpZCI6MSwidXNlciI6ImFkbWluIn1dfQ==" />
    </response>
</request>
```

#### 输出JSON结果
```json
{
    "id": 1,
    "url": "https://example.com/api/users?page=1&size=10",
    "method": "GET",
    "status": 200,
    "requestHeaders": "GET /api/users?page=1&size=10 HTTP/1.1\r\nHost: example.com",
    "requestBody": "",
    "responseBody": "{\"data\":[{\"id\":1,\"user\":\"admin\"}]}"
}
```

### 示例2：Base64编码格式转换
#### 输入XML片段
```xml
<request scheme="https" host="api.example.com" path="/submit" method="POST">
    <raw encoding="base64">UE9TVCAvc3VibWl0IEhUVFAvMS4xDQpIb3N0OiBhcGkuZXhhbXBsZS5jb20NCkNvbnRlbnQtVHlwZTogYXBwbGljYXRpb24vanNvbg0KQ29udGVudC1MZW5ndGg6IDI3DQoNCnsibmFtZSI6InRlc3QiLCJ2YWx1ZSI6MTIzfQ==</raw>
    <response status="200">
        <body encoding="base64" value="eyJzdGF0dXMiOiJzdWNjZXNzIiwiaWQiOjQ1Nn0=" />
    </response>
</request>
```

#### 输出JSON结果
```json
{
    "id": 1,
    "url": "https://api.example.com/submit",
    "method": "POST",
    "status": 200,
    "requestHeaders": "POST /submit HTTP/1.1\r\nHost: api.example.com\r\nContent-Type: application/json\r\nContent-Length: 27",
    "requestBody": "{\"name\":\"test\",\"value\":123}",
    "responseBody": "{\"status\":\"success\",\"id\":456}"
}
```

### 示例3：压缩数据处理
#### 输入XML片段
```xml
<request scheme="https" host="app.example.com" path="/data" method="GET">
    <response status="200">
        <body compressedBinaryValue="true" value="H4sIAAAAAAAAA6tWyk5NzCvJzE21UkoD8ZNTSzLz8pNTrJSUUotyc+OSc/ILUosUkvMrSvKTSzKTU+2UkvNzSjJSixSslKqVrJSqAQAAAP//AQAA//8DAACAPwAAAA==" />
    </response>
</request>
```

#### 输出JSON结果
```json
{
    "id": 1,
    "url": "https://app.example.com/data",
    "method": "GET",
    "status": 200,
    "requestHeaders": "GET /data HTTP/1.1\r\nHost: app.example.com",
    "requestBody": "",
    "responseBody": "{\"message\":\"Hello World\",\"timestamp\":1640995200}"
}
```

## ⚠️ 注意事项

### 📋 使用限制

1. **文件格式要求**
   - 仅支持标准的AppScan XML格式
   - XML文件必须格式正确，无语法错误
   - 编码格式支持UTF-8和UTF-16

2. **数据处理限制**
   - 超大文件可能影响处理速度
   - 二进制响应数据可能无法完全解析
   - 部分特殊编码可能需要手动处理

3. **兼容性说明**
   - 主要针对AppScan导出格式设计
   - 其他工具的XML格式可能需要调整
   - 建议先用小文件测试兼容性

### 🛡️ 安全建议

1. **敏感数据处理**
   - 转换前检查XML中是否包含敏感信息
   - 输出的JSON文件注意保护
   - 不要在不安全的环境中处理敏感数据

2. **文件安全**
   - 确保输入文件来源可信
   - 输出文件存储在安全位置
   - 处理完成后及时清理临时文件

## 🔧 故障排除

### 常见问题

1. **转换失败**
   - 检查XML文件格式是否正确
   - 确认文件编码格式
   - 查看错误日志定位问题

2. **中文乱码**
   - 确认原始XML文件编码
   - 检查系统环境编码设置
   - 尝试手动指定编码格式

3. **响应体为空**
   - 检查原始XML中是否有响应数据
   - 确认压缩数据是否正确
   - 查看是否为二进制数据

### 技术支持

如遇到问题，请提供：
- 输入XML文件的格式示例
- 错误信息和日志
- 期望的输出格式
- 系统环境信息

## 📈 扩展功能

### 自定义转换规则

如需支持其他XML格式，可以修改转换器：

1. **修改XML解析逻辑**
2. **调整JSON输出格式**
3. **添加新的数据处理方法**
4. **扩展错误处理机制**

### 批量处理

支持批量转换多个XML文件：
```bash
# 批量转换当前目录下所有XML文件
for file in *.xml; do
    java -cp burpsuite-tool.jar burp.utils.XmlToJsonConverter "$file" "${file%.xml}.json"
done
```
