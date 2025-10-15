//package org.fog.gui.dialog;

import org.fog.gui.core.ActuatorGui;
import org.fog.gui.core.Graph;
import org.fog.gui.core.SpringUtilities;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import static com.sun.glass.ui.Cursor.setVisible;

public class AddModuleApplication extends JDialog {
    private static final long serialVersionUID = 1L;
    private JTextField moduleName;
    private JTextField moduleRam;
    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.LINE_AXIS));

        JButton addButton = new JButton("Ok");
        addButton.addActionListener(new ActionListener() {
            boolean catchedError = false;
            @Override
            public void actionPerformed(ActionEvent e) {
                if(moduleName.getText() == null || moduleName.getText() == null) {
                    JOptionPane.showMessageDialog(AddModuleApplication.this, "Please fill in all fields.", "Error", JOptionPane.ERROR_MESSAGE);
                } else {
                    if(!catchedError){
                        setVisible(false);
                    }
                }
            }
        });

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(new ActionListener() {;
            @Override
            public void actionPerformed(ActionEvent e) {
                setVisible(false);
            }
        });

        buttonPanel.add(Box.createHorizontalGlue());
        buttonPanel.add(addButton);
        buttonPanel.add(Box.createRigidArea(new Dimension(10, 0)));
        buttonPanel.add(cancelButton);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(15,15,15,15));

        return buttonPanel;
    }

    private JPanel createInputPanelArea() {
        JPanel inputPanel = new JPanel(new SpringLayout());
        inputPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel nameLabel = new JLabel("Module Name: ");
        inputPanel.add(nameLabel);
        moduleName = new JTextField();
        nameLabel.setLabelFor(moduleName);
        inputPanel.add(moduleName);

        JLabel ramLabel = new JLabel("Module RAM: ");
        inputPanel.add(ramLabel);
        moduleRam = new JTextField();
        ramLabel.setLabelFor(moduleRam);
        inputPanel.add(moduleRam);

        SpringUtilities.makeCompactGrid(inputPanel, 2, 2, 5, 5, 5, 5);

        return inputPanel;
    }

    public static void setUIFont (javax.swing.plaf.FontUIResource f){
        java.util.Enumeration keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get (key);
            if (value != null && value instanceof javax.swing.plaf.FontUIResource)
                UIManager.put (key, f);
        }
    }

}

