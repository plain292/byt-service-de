package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** QR-код со ссылкой на гугл-форму оценки качества работы сервисного центра. */
public class QrForm extends ChildForm {
    public static final String SURVEY_URL = "https://docs.google.com/forms/d/e/"
            + "1FAIpQLSdhZcExx6LSIXxk0ub55mSu-WIh23WYdGG9HY5EZhLDo7P8eA/viewform?usp=sf_link";

    private final QrCode qrCode = new QrCode(SURVEY_URL);

    public QrForm(JFrame parent) {
        super(parent, "QR-код для оценки качества работы");
        JPanel top = Style.createPanel();
        top.setBorder(Style.PADDING);
        top.setLayout(new BorderLayout());
        top.add(Style.createTitle("Оцените нашу работу"), BorderLayout.NORTH);
        top.add(new JLabel("Наведите камеру телефона на код, чтобы открыть опрос."), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        JLabel picture = new JLabel(new ImageIcon(qrCode.toImage(8, 3)), SwingConstants.CENTER);
        add(picture, BorderLayout.CENTER);
        JPanel buttons = Style.createPanel();
        buttons.setLayout(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(createBackButton());
        JButton saveButton = Style.createButton("Сохранить в PNG");
        saveButton.addActionListener(event -> saveImage());
        buttons.add(saveButton);
        add(buttons, BorderLayout.SOUTH);
        showCentered();
    }

    private void saveImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Сохранение QR-кода");
        chooser.setSelectedFile(new File("qr_opros.png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            ImageIO.write(qrCode.toImage(10, 4), "png", chooser.getSelectedFile());
            Messages.showInfo(this, "QR-код сохранён: " + chooser.getSelectedFile().getName());
        } catch (IOException exception) {
            Messages.showError(this, "Не удалось сохранить файл: " + exception.getMessage());
        }
    }
}
