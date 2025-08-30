package burp.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.util.Base64;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipEntry;

/**
 * XML请求文件转换为JSON格式的工具类
 * 支持AppScan等工具导出的XML格式转换
 */
@Slf4j
public class XmlToJsonConverter {
    
    /**
     * 将XML文件转换为JSON格式
     * 
     * @param xmlFilePath XML文件路径
     * @param outputJsonPath 输出JSON文件路径
     * @return 转换是否成功
     */
    public static boolean convertXmlToJson(String xmlFilePath, String outputJsonPath) {
        try {
            // 解析XML文件
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new File(xmlFilePath));
            
            // 获取所有request节点
            NodeList requestNodes = document.getElementsByTagName("request");
            JSONArray jsonArray = new JSONArray();
            
            for (int i = 0; i < requestNodes.getLength(); i++) {
                Element requestElement = (Element) requestNodes.item(i);
                JSONObject requestJson = convertRequestToJson(requestElement, i + 1);
                if (requestJson != null) {
                    jsonArray.add(requestJson);
                }
            }
            
            // 写入JSON文件
            try (FileWriter writer = new FileWriter(outputJsonPath, java.nio.charset.StandardCharsets.UTF_8)) {
                // 使用格式化输出，兼容不同版本的FastJSON2
                String jsonString;
                try {
                    // 尝试使用新版本的格式化方式
                    jsonString = JSON.toJSONString(jsonArray, com.alibaba.fastjson2.JSONWriter.Feature.PrettyFormat);
                } catch (Exception e) {
                    // 降级到基本格式化
                    jsonString = JSON.toJSONString(jsonArray);
                }
                writer.write(jsonString);
            }
            
            log.info("成功转换 {} 个请求到JSON文件: {}", jsonArray.size(), outputJsonPath);
            return true;
            
        } catch (Exception e) {
            log.error("exd转JSON失败: {}", e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 将单个request元素转换为JSON对象
     */
    private static JSONObject convertRequestToJson(Element requestElement, int id) {
        try {
            JSONObject json = new JSONObject();
            
            // 基本信息
            json.put("id", id);
            
            // 构建URL
            String scheme = requestElement.getAttribute("scheme");
            String host = requestElement.getAttribute("host");
            String port = requestElement.getAttribute("port");
            String path = requestElement.getAttribute("path");
            
            StringBuilder urlBuilder = new StringBuilder();
            urlBuilder.append(scheme).append("://").append(host);
            if (!port.isEmpty() && !isDefaultPort(scheme, port)) {
                urlBuilder.append(":").append(port);
            }
            urlBuilder.append(path);
            
            // 添加查询参数
            String queryString = extractQueryString(requestElement);
            if (!queryString.isEmpty()) {
                urlBuilder.append("?").append(queryString);
            }
            
            json.put("url", urlBuilder.toString());
            json.put("method", requestElement.getAttribute("method"));
            
            // 解析响应状态码
            Element responseElement = (Element) requestElement.getElementsByTagName("response").item(0);
            if (responseElement != null) {
                json.put("status", Integer.parseInt(responseElement.getAttribute("status")));
            } else {
                json.put("status", 0);
            }
            
            // 解析请求头和请求体
            Element rawElement = (Element) requestElement.getElementsByTagName("raw").item(0);
            if (rawElement != null) {
                String rawContent = rawElement.getTextContent().trim();

                // 检查是否为Base64编码
                String encoding = rawElement.getAttribute("encoding");
                if ("base64".equalsIgnoreCase(encoding)) {
                    try {
                        // Base64解码
                        byte[] decodedBytes = Base64.getDecoder().decode(rawContent);
                        rawContent = new String(decodedBytes, "UTF-8");
                        log.debug("成功解码Base64编码的raw内容");
                    } catch (Exception e) {
                        log.warn("Base64解码失败，使用原始内容: {}", e.getMessage());
                    }
                }

                String[] parts = parseRawRequest(rawContent.replace("\t", ""));
                json.put("requestHeaders", parts[0]);
                json.put("requestBody", parts[1]);
            } else {
                json.put("requestHeaders", "");
                json.put("requestBody", "");
            }
            return json;
            
        } catch (Exception e) {
            log.error("转换请求元素失败: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * 判断是否为默认端口
     */
    private static boolean isDefaultPort(String scheme, String port) {
        return ("http".equals(scheme) && "80".equals(port)) ||
               ("https".equals(scheme) && "443".equals(port));
    }
    
    /**
     * 提取查询字符串
     */
    private static String extractQueryString(Element requestElement) {
        StringBuilder queryBuilder = new StringBuilder();
        NodeList paramNodes = requestElement.getElementsByTagName("parameter");
        
        for (int i = 0; i < paramNodes.getLength(); i++) {
            Element paramElement = (Element) paramNodes.item(i);
            String type = paramElement.getAttribute("type");
            
            if ("QUERY".equals(type)) {
                if (queryBuilder.length() > 0) {
                    queryBuilder.append("&");
                }
                String name = paramElement.getAttribute("name");
                String value = paramElement.getAttribute("value");
                queryBuilder.append(name).append("=").append(value);
            }
        }
        
        return queryBuilder.toString();
    }
    
    /**
     * 解析原始请求内容，分离请求头和请求体
     * 严格按照HTTP协议标准：空行分隔请求头和请求体
     */
    private static String[] parseRawRequest(String rawContent) {
        if (rawContent == null || rawContent.trim().isEmpty()) {
            return new String[]{"", ""};
        }

        // 处理不同的换行符格式，统一为\n
        String normalizedContent = rawContent.replace("\r\n", "\n").replace("\r", "\n");

        // 查找空行分隔符（HTTP协议标准：空行分隔头部和体）
        int emptyLineIndex = normalizedContent.indexOf("\n\n");

        if (emptyLineIndex != -1) {
            // 找到了空行分隔符
            String headers = normalizedContent.substring(0, emptyLineIndex);
            String body = normalizedContent.substring(emptyLineIndex + 2);

            // 将头部的换行符转换为\r\n格式
            headers = headers.replace("\n", "\r\n");
            body = body.replace("\n", "\r\n");

            return new String[]{headers, body};
        } else {
            // 没有找到空行分隔符，说明没有请求体，全部内容都是请求头
            String headers = normalizedContent.replace("\n", "\r\n");
            return new String[]{headers, ""};
        }
    }
    
    /**
     * 提取响应体内容
     */
    private static String extractResponseBody(Element bodyElement) {
        String value = bodyElement.getAttribute("value");
        String compressedBinary = bodyElement.getAttribute("compressedBinaryValue");
        String encoding = bodyElement.getAttribute("encoding");

        // 处理Base64编码的响应体
        if ("base64".equalsIgnoreCase(encoding) && !value.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.getDecoder().decode(value);
                return new String(decodedBytes, "UTF-8");
            } catch (Exception e) {
                log.warn("Base64解码响应体失败: {}", e.getMessage());
                return value;
            }
        }

        // 处理压缩的二进制响应体
        if ("true".equals(compressedBinary) && !value.isEmpty()) {
            try {
                // Base64解码
                byte[] decodedBytes = Base64.getDecoder().decode(value);

                // 尝试ZIP解压缩
                try (ByteArrayInputStream bais = new ByteArrayInputStream(decodedBytes);
                     ZipInputStream zis = new ZipInputStream(bais)) {

                    ZipEntry entry = zis.getNextEntry();
                    if (entry != null) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            baos.write(buffer, 0, len);
                        }
                        return baos.toString("UTF-8");
                    }
                }

                // 如果ZIP解压失败，尝试GZIP解压
                try (ByteArrayInputStream bais = new ByteArrayInputStream(decodedBytes);
                     java.util.zip.GZIPInputStream gzis = new java.util.zip.GZIPInputStream(bais);
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = gzis.read(buffer)) > 0) {
                        baos.write(buffer, 0, len);
                    }
                    return baos.toString("UTF-8");
                } catch (Exception gzipEx) {
                    // GZIP解压也失败，直接返回解码后的字节作为字符串
                    return new String(decodedBytes, "UTF-8");
                }

            } catch (Exception e) {
                log.warn("解压缩响应体失败，尝试直接Base64解码: {}", e.getMessage());
                try {
                    byte[] decodedBytes = Base64.getDecoder().decode(value);
                    return new String(decodedBytes, "UTF-8");
                } catch (Exception decodeEx) {
                    log.warn("Base64解码也失败，返回原始内容: {}", decodeEx.getMessage());
                    return value;
                }
            }
        }

        return value;
    }
    
    /**
     * 命令行工具入口
     */
    public static void main(String[] args) {
//        if (args.length != 2) {
//            System.out.println("使用方法: java exdToJsonConverter <input.exd> <output.json>");
//            System.out.println("示例: java exdToJsonConverter request.exd requests.json");
//            return;
//        }
//
//        String inputFile = args[0];
//        String outputFile = args[1];
//
        if (convertXmlToJson("D:\\namespace\\burpsuits\\src\\main\\resources\\request.xml", "D:\\namespace\\burpsuits\\src\\main\\resources\\request.json")) {
            System.out.println("转换成功！输出文件");
        } else {
            System.out.println("转换失败！请检查输入文件格式。");
        }
    }
}
