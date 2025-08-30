package burp.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SessionConfigDialog extends JDialog {
    private JTextField sessionNameField;
    private JTextField permissionLevelField;
    private JPanel keyValuePanel;
    private List<KeyValueRow> keyValueRows;
    private JScrollPane scrollPane;
    
    public SessionConfigDialog(Frame parent) {
        super(parent, "会话配置", true);
        keyValueRows = new ArrayList<>();
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(500, 400);
        setLocationRelativeTo(parent);
    }
    
    private void initializeComponents() {
        // 会话名称输入框
        sessionNameField = new JTextField(20);
        
        // 权限级别输入框
        permissionLevelField = new JTextField(10);
        
        // Key-Value面板
        keyValuePanel = new JPanel();
        keyValuePanel.setLayout(new BoxLayout(keyValuePanel, BoxLayout.Y_AXIS));
        keyValuePanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        
        // 滚动面板
        scrollPane = new JScrollPane(keyValuePanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        // 添加初始的key-value行
        addKeyValueRow();
    }
    
    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // 顶部面板 - 会话名称和权限级别
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        
        // 会话名称
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 5, 5);
        topPanel.add(new JLabel("会话名称:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        topPanel.add(sessionNameField, gbc);
        
        // 权限级别
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        topPanel.add(new JLabel("权限级别:"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        topPanel.add(permissionLevelField, gbc);
        
        add(topPanel, BorderLayout.NORTH);
        
        // 中间面板 - Key-Value输入区域
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createTitledBorder("键值对配置"));
        
        // 添加按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addButton = new JButton("添加键值对");
        addButton.addActionListener(e -> addKeyValueRow());
        buttonPanel.add(addButton);
        
        centerPanel.add(buttonPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        
        add(centerPanel, BorderLayout.CENTER);
        
        // 底部按钮面板
        JPanel bottomPanel = new JPanel(new FlowLayout());
        JButton okButton = new JButton("确定");
        JButton cancelButton = new JButton("取消");
        
        okButton.addActionListener(e -> onOkClicked());
        cancelButton.addActionListener(e -> dispose());
        
        bottomPanel.add(okButton);
        bottomPanel.add(cancelButton);
        
        add(bottomPanel, BorderLayout.SOUTH);
    }
    
    private void setupEventHandlers() {
        // 权限级别输入验证
        permissionLevelField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent evt) {
                char c = evt.getKeyChar();
                if (!Character.isDigit(c) && c != java.awt.event.KeyEvent.VK_BACK_SPACE) {
                    evt.consume();
                }
            }
        });
    }
    
    private void addKeyValueRow() {
        KeyValueRow row = new KeyValueRow();
        keyValueRows.add(row);
        keyValuePanel.add(row.getPanel());
        
        // 刷新面板
        keyValuePanel.revalidate();
        keyValuePanel.repaint();
        
        // 滚动到底部
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }
    
    private void removeKeyValueRow(KeyValueRow row) {
        keyValueRows.remove(row);
        keyValuePanel.remove(row.getPanel());
        
        // 确保至少有一行
        if (keyValueRows.isEmpty()) {
            addKeyValueRow();
        }
        
        keyValuePanel.revalidate();
        keyValuePanel.repaint();
    }
    
    private void onOkClicked() {
        // 验证输入
        if (sessionNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入会话名称", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String permissionText = permissionLevelField.getText().trim();
        if (permissionText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入权限级别", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        try {
            int permission = Integer.parseInt(permissionText);
            if (permission < 1) {
                JOptionPane.showMessageDialog(this, "权限级别必须大于等于1", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "权限级别必须是有效的整数", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // 获取配置数据
        SessionConfig config = getSessionConfig();
        
        // 这里可以处理配置数据
        System.out.println("会话配置: " + config);
        
        dispose();
    }
    
    public SessionConfig getSessionConfig() {
        SessionConfig config = new SessionConfig();
        config.setSessionName(sessionNameField.getText().trim());
        config.setPermissionLevel(Integer.parseInt(permissionLevelField.getText().trim()));
        
        Map<String, String> keyValues = new HashMap<>();
        for (KeyValueRow row : keyValueRows) {
            String key = row.getKey().trim();
            String value = row.getValue().trim();
            if (!key.isEmpty()) {
                keyValues.put(key, value);
            }
        }
        config.setKeyValues(keyValues);
        
        return config;
    }
    
    // 内部类：Key-Value行
    private class KeyValueRow {
        private JPanel panel;
        private JTextField keyField;
        private JTextField valueField;
        private JButton removeButton;
        
        public KeyValueRow() {
            createPanel();
        }
        
        private void createPanel() {
            panel = new JPanel(new GridBagLayout());
            panel.setBorder(new EmptyBorder(2, 2, 2, 2));
            
            keyField = new JTextField(15);
            valueField = new JTextField(15);
            removeButton = new JButton("删除");
            
            GridBagConstraints gbc = new GridBagConstraints();
            
            // Key输入框
            gbc.gridx = 0; gbc.gridy = 0;
            gbc.insets = new Insets(2, 2, 2, 2);
            panel.add(new JLabel("Key:"), gbc);
            
            gbc.gridx = 1; gbc.gridy = 0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.4;
            panel.add(keyField, gbc);
            
            // Value输入框
            gbc.gridx = 2; gbc.gridy = 0;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            panel.add(new JLabel("Value:"), gbc);
            
            gbc.gridx = 3; gbc.gridy = 0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 0.4;
            panel.add(valueField, gbc);
            
            // 删除按钮
            gbc.gridx = 4; gbc.gridy = 0;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            panel.add(removeButton, gbc);
            
            // 删除按钮事件
            removeButton.addActionListener(e -> removeKeyValueRow(this));
        }
        
        public JPanel getPanel() {
            return panel;
        }
        
        public String getKey() {
            return keyField.getText();
        }
        
        public String getValue() {
            return valueField.getText();
        }
    }
    
    // 配置数据类
    public static class SessionConfig {
        private String sessionName;
        private int permissionLevel;
        private Map<String, String> keyValues;
        
        public SessionConfig() {
            keyValues = new HashMap<>();
        }
        
        // Getters and Setters
        public String getSessionName() { return sessionName; }
        public void setSessionName(String sessionName) { this.sessionName = sessionName; }
        
        public int getPermissionLevel() { return permissionLevel; }
        public void setPermissionLevel(int permissionLevel) { this.permissionLevel = permissionLevel; }
        
        public Map<String, String> getKeyValues() { return keyValues; }
        public void setKeyValues(Map<String, String> keyValues) { this.keyValues = keyValues; }
        
        @Override
        public String toString() {
            return "SessionConfig{" +
                    "sessionName='" + sessionName + '\'' +
                    ", permissionLevel=" + permissionLevel +
                    ", keyValues=" + keyValues +
                    '}';
        }
    }
    
    // 测试主方法
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // 设置系统外观
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception e) {
                // 如果设置失败，使用默认外观
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeel());
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            
            JFrame frame = new JFrame("测试窗口");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(300, 200);
            frame.setLocationRelativeTo(null);
            
            JButton button = new JButton("打开配置对话框");
            button.addActionListener(e -> {
                SessionConfigDialog dialog = new SessionConfigDialog(frame);
                dialog.setVisible(true);
            });
            
            frame.add(button);
            frame.setVisible(true);
        });
    }
}