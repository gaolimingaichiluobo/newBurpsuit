package burp.utils;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

/**
 * XML转换工具的图形界面
 */
public class XmlConverterGUI extends JFrame {
    
    private JTextField inputFileField;
    private JTextField outputFileField;
    private JTextArea logArea;
    private JButton convertButton;
    
    public XmlConverterGUI() {
        initializeGUI();
    }
    
    private void initializeGUI() {
        setTitle("数据转换工具 - EXD/XML转JSON");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(600, 500);
        setLocationRelativeTo(null);
        
        // 创建主面板
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        // 创建输入面板
        JPanel inputPanel = createInputPanel();
        mainPanel.add(inputPanel, BorderLayout.NORTH);
        
        // 创建日志面板
        JPanel logPanel = createLogPanel();
        mainPanel.add(logPanel, BorderLayout.CENTER);
        
        // 创建按钮面板
        JPanel buttonPanel = createButtonPanel();
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
    }
    
    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("文件选择"));
        GridBagConstraints gbc = new GridBagConstraints();
        
        // 输入文件
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 5, 5);
        panel.add(new JLabel("输入文件 (EXD/XML):"), gbc);
        
        gbc.gridx = 1; gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        inputFileField = new JTextField();
        panel.add(inputFileField, gbc);
        
        gbc.gridx = 2; gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        JButton browseInputButton = new JButton("浏览");
        browseInputButton.addActionListener(e -> browseInputFile());
        panel.add(browseInputButton, gbc);
        
        // 输出文件
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel("输出JSON文件:"), gbc);
        
        gbc.gridx = 1; gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        outputFileField = new JTextField();
        panel.add(outputFileField, gbc);
        
        gbc.gridx = 2; gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        JButton browseOutputButton = new JButton("浏览");
        browseOutputButton.addActionListener(e -> browseOutputFile());
        panel.add(browseOutputButton, gbc);
        
        return panel;
    }
    
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("转换日志"));
        
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setPreferredSize(new Dimension(580, 300));
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout());
        
        convertButton = new JButton("开始转换");
        convertButton.addActionListener(new ConvertActionListener());
        panel.add(convertButton);
        
        JButton clearButton = new JButton("清空日志");
        clearButton.addActionListener(e -> logArea.setText(""));
        panel.add(clearButton);
        
        JButton exitButton = new JButton("关闭");
        exitButton.addActionListener(e -> {
            // 只关闭当前窗口，不退出整个程序
            this.dispose();
        });
        panel.add(exitButton);
        
        return panel;
    }
    
    private void browseInputFile() {
        JFileChooser fileChooser = new JFileChooser();

        // 创建多个文件过滤器
        FileNameExtensionFilter exdFilter = new FileNameExtensionFilter("EXD文件 (*.exd)", "exd");
        FileNameExtensionFilter xmlFilter = new FileNameExtensionFilter("XML文件 (*.xml)", "xml");
        FileNameExtensionFilter allXmlFilter = new FileNameExtensionFilter("所有XML格式 (*.exd, *.xml)", "exd", "xml");
        FileNameExtensionFilter allFilter = new FileNameExtensionFilter("所有文件 (*.*)", "*");

        // 添加过滤器，优先显示EXD文件
        fileChooser.addChoosableFileFilter(exdFilter);
        fileChooser.addChoosableFileFilter(xmlFilter);
        fileChooser.addChoosableFileFilter(allXmlFilter);
        fileChooser.addChoosableFileFilter(allFilter);

        // 设置默认过滤器为EXD文件
        fileChooser.setFileFilter(exdFilter);

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            inputFileField.setText(selectedFile.getAbsolutePath());

            // 自动设置输出文件名 - 统一输出为JSON格式
            String inputPath = selectedFile.getAbsolutePath();
            String outputPath;

            // 获取文件名（不含扩展名）
            String fileName = selectedFile.getName();
            int lastDotIndex = fileName.lastIndexOf('.');
            if (lastDotIndex > 0) {
                fileName = fileName.substring(0, lastDotIndex);
            }

            // 构建输出路径，统一使用.json扩展名
            String parentDir = selectedFile.getParent();
            outputPath = parentDir + File.separator + fileName + ".json";

            outputFileField.setText(outputPath);
        }
    }
    
    private void browseOutputFile() {
        JFileChooser fileChooser = new JFileChooser();

        // 设置默认文件名（如果输入文件已选择）
        String inputFile = inputFileField.getText().trim();
        if (!inputFile.isEmpty()) {
            File input = new File(inputFile);
            String baseName = input.getName();
            int lastDotIndex = baseName.lastIndexOf('.');
            if (lastDotIndex > 0) {
                baseName = baseName.substring(0, lastDotIndex);
            }
            fileChooser.setSelectedFile(new File(input.getParent(), baseName + ".json"));
        }

        // 设置文件过滤器
        FileNameExtensionFilter jsonFilter = new FileNameExtensionFilter("JSON文件 (*.json)", "json");
        fileChooser.setFileFilter(jsonFilter);

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            String path = selectedFile.getAbsolutePath();

            // 确保文件扩展名为.json
            if (!path.toLowerCase().endsWith(".json")) {
                path += ".json";
            }
            outputFileField.setText(path);
        }
    }
    
    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    private class ConvertActionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String inputFile = inputFileField.getText().trim();
            String outputFile = outputFileField.getText().trim();
            
            if (inputFile.isEmpty()) {
                JOptionPane.showMessageDialog(XmlConverterGUI.this, 
                    "请选择输入exd文件！", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            if (outputFile.isEmpty()) {
                JOptionPane.showMessageDialog(XmlConverterGUI.this, 
                    "请指定输出JSON文件！", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // 在后台线程执行转换
            convertButton.setEnabled(false);
            appendLog("开始转换...");
            appendLog("输入文件: " + inputFile);
            appendLog("输出文件: " + outputFile);
            
            new Thread(() -> {
                try {
                    boolean success = XmlToJsonConverter.convertXmlToJson(inputFile, outputFile);
                    
                    SwingUtilities.invokeLater(() -> {
                        if (success) {
                            appendLog("转换成功完成！");
                            JOptionPane.showMessageDialog(XmlConverterGUI.this, 
                                "转换成功！\n输出文件: " + outputFile, 
                                "成功", JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            appendLog("转换失败！请检查输入文件格式。");
                            JOptionPane.showMessageDialog(XmlConverterGUI.this, 
                                "转换失败！请检查输入文件格式。", 
                                "错误", JOptionPane.ERROR_MESSAGE);
                        }
                        convertButton.setEnabled(true);
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        appendLog("转换过程中发生异常: " + ex.getMessage());
                        JOptionPane.showMessageDialog(XmlConverterGUI.this, 
                            "转换过程中发生异常: " + ex.getMessage(), 
                            "错误", JOptionPane.ERROR_MESSAGE);
                        convertButton.setEnabled(true);
                    });
                }
            }).start();
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ClassNotFoundException | InstantiationException |
                     IllegalAccessException | UnsupportedLookAndFeelException e) {
                // 使用默认外观
                System.err.println("无法设置系统外观，使用默认外观: " + e.getMessage());
            }

            new XmlConverterGUI().setVisible(true);
        });
    }
}
