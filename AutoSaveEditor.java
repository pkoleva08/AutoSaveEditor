import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class AutoSaveEditor extends JFrame {
    private JTextArea textArea;
    private JLabel statusLabel;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> scheduledTask;
    private final String FILE_NAME = "snapshot.txt";

    public AutoSaveEditor() {
        setTitle("Auto-Save Text Editor");
        setSize(700, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        textArea = new JTextArea();
        textArea.setFont(new Font("SansSerif", Font.PLAIN, 20));
        statusLabel = new JLabel(" Статус: Очакване на въвеждане...");
        scheduler = Executors.newSingleThreadScheduledExecutor();

        textArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { resetTimer(); }
            public void removeUpdate(DocumentEvent e) { resetTimer(); }
            public void changedUpdate(DocumentEvent e) { resetTimer(); }
        });

        add(new JScrollPane(textArea), "Center");
        add(statusLabel, "South");

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                scheduler.shutdown();
            }
        });
    }

    private void resetTimer() {
        if (scheduledTask != null && !scheduledTask.isDone()) {
            scheduledTask.cancel(false);
        }

        statusLabel.setText(" Статус: Въвеждане...");

        scheduledTask = scheduler.schedule(this::saveSnapshot, 2, TimeUnit.SECONDS);
    }

    private void saveSnapshot() {
        final String[] contentHolder = new String[1];

        try {
            if (SwingUtilities.isEventDispatchThread()) {
                contentHolder[0] = textArea.getText();
            } else {
                SwingUtilities.invokeAndWait(() -> contentHolder[0] = textArea.getText());
            }
        } catch (InterruptedException | InvocationTargetException e) {
            Thread.currentThread().interrupt();
            SwingUtilities.invokeLater(() -> statusLabel.setText(" Статус: Грешка при четене!"));
            return;
        }

        String content = contentHolder[0];

        try (FileWriter writer = new FileWriter(FILE_NAME)) {
            writer.write(content);
            SwingUtilities.invokeLater(() ->
                statusLabel.setText(" Статус: Snapshot записан автоматично в " + FILE_NAME)
            );
            System.out.println("Автоматичен запис завършен.");
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> statusLabel.setText(" Статус: Грешка при запис!"));
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new AutoSaveEditor().setVisible(true);
        });
    }
}