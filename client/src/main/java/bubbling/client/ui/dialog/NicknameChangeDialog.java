package bubbling.client.ui.dialog;

import bubbling.client.LiveSession;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;
import java.util.function.Consumer;

import static bubbling.client.ui.style.Styles.*;

/** Modal dialog for updating the user's account nickname. */
public final class NicknameChangeDialog extends JDialog {
    private static final Color FIELD_LABEL = color("575164"), INPUT_INK = color("484252");

    public NicknameChangeDialog(Window owner, String currentNickname, boolean editable, Consumer<String> save) {
        super(owner, "닉네임 변경", ModalityType.APPLICATION_MODAL);
        Objects.requireNonNull(save);
        String existing = currentNickname == null ? "" : currentNickname.strip();
        ModalStyle.prepare(this);
        JPanel body = ModalStyle.surface(18);
        body.add(ModalStyle.header(getTitle(), editable
                ? "계정 프로필에 표시할 새 닉네임을 입력해 주세요."
                : "로그인 후 닉네임을 변경할 수 있어요.", this::dispose), BorderLayout.NORTH);

        JPanel form = column();
        JTextField nicknameField = input("사용할 새 닉네임을 입력해주세요");
        nicknameField.setText(existing);
        nicknameField.setFont(font(10, false));
        nicknameField.setForeground(INPUT_INK);
        nicknameField.setBackground(SURFACE);
        nicknameField.putClientProperty("FlatLaf.style", "arc: 10; borderColor: #e7e2ef");
        nicknameField.setPreferredSize(new Dimension(0, 40));
        nicknameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        nicknameField.setMinimumSize(new Dimension(0, 40));
        nicknameField.setEnabled(editable);
        append(form, field("새 닉네임", "한글·영문·숫자 2~32자", nicknameField), 0);
        body.add(ModalStyle.scrollContent(form), BorderLayout.CENTER);

        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(ModalStyle.action("취소", false, this::dispose));
        JButton commit = ModalStyle.action("변경 저장", true, () -> submit(nicknameField, existing, save));
        commit.setEnabled(editable);
        actions.add(commit);
        body.add(actions, BorderLayout.SOUTH);

        nicknameField.addActionListener(e -> commit.doClick());

        setContentPane(body);
        setSize(480, 300);
        ModalStyle.install(this);
        if (editable) {
            SwingUtilities.invokeLater(() -> {
                nicknameField.requestFocusInWindow();
                nicknameField.selectAll();
            });
        }
    }

    private void submit(JTextField nicknameField, String existing, Consumer<String> save) {
        UiErrors.perform(this, () -> {
            String next = nicknameField.getText().strip();
            if (next.length() < 2 || next.length() > 32 || !next.matches(LiveSession.NICKNAME_FORMAT)) {
                nicknameField.requestFocusInWindow();
                nicknameField.selectAll();
                throw new IllegalArgumentException("닉네임은 한글·영문·숫자 2~32자로 입력해 주세요.");
            }
            if (next.equals(existing)) {
                nicknameField.requestFocusInWindow();
                nicknameField.selectAll();
                throw new IllegalArgumentException("현재 닉네임과 다른 새 닉네임을 입력해 주세요.");
            }
            save.accept(next);
            dispose();
        });
    }

    private static JPanel field(String caption, String hint, JComponent input) {
        JPanel field = column();
        JLabel name = label(caption, 10, FIELD_LABEL);
        name.setFont(font(10, true));
        name.setLabelFor(input);
        FlowLayout layout = new FlowLayout(FlowLayout.LEFT, 0, 0);
        layout.setAlignOnBaseline(true);
        JPanel labelRow = panel(layout);
        labelRow.add(name);
        if (hint != null && !hint.isBlank()) {
            labelRow.add(Box.createHorizontalStrut(8));
            labelRow.add(label(hint, 10, MUTED));
        }
        labelRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, labelRow.getPreferredSize().height));
        append(field, labelRow, 7);
        append(field, input, 0);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        return field;
    }
}
