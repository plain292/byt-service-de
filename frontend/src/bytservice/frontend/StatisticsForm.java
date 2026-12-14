package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Статистика работы отдела обслуживания (п. 2.5 ТЗ). */
public class StatisticsForm extends ChildForm {

    public StatisticsForm(JFrame parent, AppContext context) {
        super(parent, "Статистика отдела обслуживания");
        List<RepairRequest> requests = context.getStore().getRequests();
        JPanel top = Style.createPanel();
        top.setLayout(new BorderLayout());
        top.setBorder(Style.PADDING);
        top.add(Style.createTitle("Статистика"), BorderLayout.NORTH);
        top.add(new JLabel(createSummary(requests)), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        DefaultListModel<String> faultModel = new DefaultListModel<>();
        for (Map.Entry<String, Integer> entry : StatisticsService.countByFault(requests).entrySet()) {
            faultModel.addElement(entry.getKey() + " — " + entry.getValue());
        }
        JPanel center = Style.createPanel();
        center.setLayout(new BorderLayout());
        center.setBorder(Style.PADDING);
        center.add(new JLabel("Статистика по типам неисправностей:"), BorderLayout.NORTH);
        center.add(new JScrollPane(new JList<>(faultModel)), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel buttons = Style.createPanel();
        buttons.setLayout(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(createBackButton());
        add(buttons, BorderLayout.SOUTH);
        setSize(560, 460);
        setLocationRelativeTo(parent);
        setVisible(true);
    }

    private static String createSummary(List<RepairRequest> requests) {
        OptionalDouble average = StatisticsService.averageRepairDays(requests);
        String averageText = average.isPresent() ? String.format("%.1f дн.", average.getAsDouble()) : "нет данных";
        StringBuilder byType = new StringBuilder();
        for (Map.Entry<String, Integer> entry : StatisticsService.countByTechType(requests).entrySet()) {
            byType.append("<br>&nbsp;&nbsp;").append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return "<html>Всего заявок: <b>" + requests.size() + "</b>"
                + "<br>Количество выполненных заявок: <b>" + StatisticsService.countCompleted(requests) + "</b>"
                + "<br>Среднее время выполнения заявки: <b>" + averageText + "</b>"
                + "<br>Заявок по видам техники:" + byType + "</html>";
    }
}
