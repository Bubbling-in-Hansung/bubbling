package bubbling.client.ui.screen;

import bubbling.client.ui.dialog.CharacterPickerDialog;
import bubbling.client.ui.dialog.NicknameChangeDialog;
import bubbling.client.ui.dialog.PasswordChangeDialog;
import bubbling.client.ui.dialog.UiErrors;
import bubbling.client.ui.drawing.CharacterArt;
import bubbling.client.ui.model.CharacterChoice;
import bubbling.client.ui.model.ConversationMode;
import bubbling.client.ui.model.RoomView;
import bubbling.client.ui.model.UiData;
import bubbling.client.ui.model.UiSession;
import bubbling.common.dto.bubble.BubbleDto;
import bubbling.common.dto.game.GameResultDto;
import bubbling.common.dto.game.MyGameHistoryResponse;
import bubbling.common.dto.user.UserDto;
import bubbling.common.enums.BubbleStatus;
import bubbling.common.enums.GameType;
import bubbling.common.enums.ProfileCharacter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import static bubbling.client.ui.style.Styles.*;

/** User profile screen showing account details, bubble/chat activity, and mini-game history. */
public final class ProfileScreen extends JPanel {
    private static final int MAX_CONTENT_WIDTH = 980;
    private static final Color ART_BG = color("eee7fb");
    private static final Color GOLD_BG = color("fff4d6");
    private static final Color GOLD_INK = color("b47b00");
    private static final Color SILVER_BG = color("eff2f8");
    private static final Color SILVER_INK = color("59637a");
    private static final Color BRONZE_BG = color("fceee3");
    private static final Color BRONZE_INK = color("9e5a28");
    private static final Color RANK_OTHER_BG = color("f1eef7");
    private static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    private enum ActivityTab {
        MY_BUBBLES("비눗방울 생성"),
        PARTICIPATED_CHATS("참여한 비눗방울");

        private final String label;

        ActivityTab(String label) {
            this.label = label;
        }
    }

    private final JPanel content = new JPanel() {
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(MAX_CONTENT_WIDTH, super.getMaximumSize().height);
        }
    };
    private final UiSession session;
    private final Consumer<ProfileCharacter> saveProfile;
    private final Consumer<String> saveNickname;
    private final Consumer<RoomView> enterRoom;
    private final Runnable refreshData;

    private boolean signedIn;
    private String currentNickname = "";
    private ActivityTab activeActivityTab = ActivityTab.MY_BUBBLES;
    private GameType activeGameType = GameType.DINOSAUR_RUN;

    private final JLabel spaceTitle = title("나의 공간", 24);
    private final JLabel accountId = title("", 12);
    private final JLabel accountNickname = title("", 12);
    private final JLabel createdAt = title("", 12);

    private final Map<ActivityTab, JButton> activityTabButtons = new EnumMap<>(ActivityTab.class);
    private final JPanel activityBody = column();

    private final Map<GameType, JButton> gameTabButtons = new EnumMap<>(GameType.class);
    private final JLabel maxScoreValue = title("—", 18);
    private final JLabel totalScoreValue = title("—", 18);
    private final JLabel averageScoreValue = title("—", 18);
    private final JPanel gameHistoryBody = column();

    public ProfileScreen(UiData data, Consumer<ProfileCharacter> saveProfile) {
        this(data, saveProfile, nickname -> {}, room -> {}, () -> {});
    }

    public ProfileScreen(UiData data,
                         Consumer<ProfileCharacter> saveProfile,
                         Consumer<RoomView> enterRoom,
                         Runnable refreshData) {
        this(data, saveProfile, nickname -> {}, enterRoom, refreshData);
    }

    public ProfileScreen(UiData data,
                         Consumer<ProfileCharacter> saveProfile,
                         Consumer<String> saveNickname,
                         Consumer<RoomView> enterRoom,
                         Runnable refreshData) {
        super(new BorderLayout());
        this.saveProfile = Objects.requireNonNull(saveProfile);
        this.saveNickname = Objects.requireNonNull(saveNickname);
        this.enterRoom = Objects.requireNonNull(enterRoom);
        this.refreshData = Objects.requireNonNull(refreshData);
        this.session = data.session();

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        setBackground(BG);
        pad(content, 32);

        append(content, createHeroCard(), 22);
        append(content, createActivityCard(), 22);
        append(content, createGameStatsCard(), 0);

        JPanel centered = new JPanel(new BorderLayout()) {
            @Override
            public void doLayout() {
                int width = Math.min(MAX_CONTENT_WIDTH, getWidth());
                content.setBounds((getWidth() - width) / 2, 0, width,
                        Math.max(content.getPreferredSize().height, getHeight()));
            }
        };
        centered.setOpaque(false);
        centered.add(content);
        add(scroll(centered));
        refresh();
    }

    private JPanel createHeroCard() {
        JPanel hero = card(Color.WHITE, 44);
        hero.setLayout(new BorderLayout(25, 0));
        pad(hero, 25);
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        hero.setPreferredSize(new Dimension(900, 210));

        JComponent art = new JComponent() {
            @Override
            protected void paintComponent(Graphics s) {
                Graphics2D g = graphics(s);
                g.setColor(ART_BG);
                g.fillRoundRect(0, 0, 130, 145, 50, 50);
                CharacterArt.paint(g, 20, 15, 1.25, session.character());
                g.dispose();
            }
        };
        art.setPreferredSize(new Dimension(140, 145));
        hero.add(art, BorderLayout.WEST);

        JPanel copy = column();
        append(copy, label("MY LITTLE SPACE", 11, PURPLE), 9);
        append(copy, spaceTitle, 9);
        append(copy, label("나만의 캐릭터와 함께 마음을 나눠요", 12, MUTED), 16);
        JPanel actions = panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.add(button("캐릭터 변경", false, this::characters));
        actions.add(Box.createHorizontalStrut(8));
        actions.add(button("닉네임 변경", false, this::changeNickname));
        actions.add(Box.createHorizontalStrut(8));
        actions.add(button("비밀번호 변경", false, this::changePassword));
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, actions.getPreferredSize().height));
        append(copy, actions, 0);
        hero.add(copy);

        JPanel account = column();
        account.setPreferredSize(new Dimension(260, 140));
        account.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, LINE),
                BorderFactory.createEmptyBorder(12, 20, 0, 0)));
        setAccount(null);
        append(account, accountRow("계정 아이디", accountId), 16);
        append(account, accountRow("계정 닉네임", accountNickname), 16);
        append(account, accountRow("가입일", createdAt), 0);
        hero.add(account, BorderLayout.EAST);
        return hero;
    }

    private JPanel createActivityCard() {
        JPanel section = card(Color.WHITE, 32);
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        pad(section, 24);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel header = panel(new BorderLayout(12, 0));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel headerCopy = column();
        append(headerCopy, title("나의 활동 이력", 17), 3);
        append(headerCopy, label("내가 만든 비눗방울과 참여한 다른 사용자의 채팅방 이력을 확인해요.", 11, MUTED), 0);
        header.add(headerCopy, BorderLayout.WEST);

        JPanel tabRow = panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        for (ActivityTab tab : ActivityTab.values()) {
            JButton btn = categoryTab(tab.label, () -> selectActivityTab(tab));
            activityTabButtons.put(tab, btn);
            tabRow.add(btn);
        }
        JButton refreshBtn = refreshButton(() -> {
            if (signedIn) {
                refreshData.run();
            }
        });
        tabRow.add(refreshBtn);
        header.add(tabRow, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));

        append(section, header, 16);
        activityBody.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.add(activityBody);
        return section;
    }

    private JPanel createGameStatsCard() {
        JPanel section = card(Color.WHITE, 32);
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        pad(section, 24);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel header = panel(new BorderLayout(12, 0));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel headerCopy = column();
        append(headerCopy, title("내 게임 기록", 17), 3);
        append(headerCopy, label("미니게임별 최고·누적·평균 점수와 최근 플레이 기록을 확인해요.", 11, MUTED), 0);
        header.add(headerCopy, BorderLayout.WEST);

        JPanel gameTabs = panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton dinoTab = categoryTab("공룡 달리기", () -> selectGameType(GameType.DINOSAUR_RUN));
        JButton catchTab = categoryTab("좋아하는 아이템 잡기", () -> selectGameType(GameType.CATCH_FAVORITE));
        gameTabButtons.put(GameType.DINOSAUR_RUN, dinoTab);
        gameTabButtons.put(GameType.CATCH_FAVORITE, catchTab);
        gameTabs.add(dinoTab);
        gameTabs.add(catchTab);
        header.add(gameTabs, BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        append(section, header, 16);

        JPanel metrics = panel(new GridLayout(1, 3, 12, 0));
        metrics.setAlignmentX(Component.LEFT_ALIGNMENT);
        metrics.add(createMetricTile("최고 점수", maxScoreValue));
        metrics.add(createMetricTile("누적 점수", totalScoreValue));
        metrics.add(createMetricTile("평균 점수", averageScoreValue));
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        append(section, metrics, 16);

        gameHistoryBody.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.add(gameHistoryBody);
        return section;
    }

    private static JPanel createMetricTile(String caption, JLabel valueLabel) {
        JPanel tile = card(SOFT, 18, false);
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        pad(tile, 14);
        append(tile, label(caption, 11, SUBTLE), 6);
        valueLabel.setForeground(PURPLE);
        append(tile, valueLabel, 0);
        return tile;
    }

    public void setAccount(UserDto user) {
        signedIn = user != null;
        currentNickname = user == null || user.nickname() == null ? "" : user.nickname();
        spaceTitle.setText(user == null ? "나의 공간" : user.nickname() + "님의 공간");
        accountId.setText(user == null ? "—" : user.loginId());
        accountNickname.setText(user == null ? "—" : user.nickname());
        accountId.setToolTipText(user == null ? null : user.loginId());
        accountNickname.setToolTipText(user == null ? null : user.nickname());
        createdAt.setText(user == null ? "—" : accountDate(user.createdAt()));
        refresh();
    }

    public void refresh() {
        activityTabButtons.forEach((tab, btn) -> selectCategoryTab(btn, tab == activeActivityTab));
        gameTabButtons.forEach((type, btn) -> selectCategoryTab(btn, type == activeGameType));
        rebuildActivityBody();
        rebuildGameBody();
        revalidate();
        repaint();
    }

    private void selectActivityTab(ActivityTab tab) {
        if (tab == null) return;
        activeActivityTab = tab;
        refresh();
    }

    private void selectGameType(GameType gameType) {
        if (gameType == null) return;
        activeGameType = gameType;
        if (signedIn && session.myGameStatistics(gameType) == null) {
            session.requestMyGameStatistics(gameType);
        }
        refresh();
    }

    private void rebuildActivityBody() {
        activityBody.removeAll();
        if (activeActivityTab == ActivityTab.MY_BUBBLES) {
            List<BubbleDto> myBubbles = session.myBubbles();
            if (myBubbles.isEmpty()) {
                appendEmptyRow(activityBody, "아직 생성한 비눗방울이 없어요.");
            } else {
                for (int i = 0; i < myBubbles.size(); i++) {
                    append(activityBody, createMyBubbleRow(myBubbles.get(i)), i < myBubbles.size() - 1 ? 8 : 0);
                }
            }
        } else {
            List<UiSession.Room> participated = session.participatedOtherRooms();
            if (participated.isEmpty()) {
                appendEmptyRow(activityBody, "아직 참여한 다른 사용자의 채팅방이 없어요.");
            } else {
                for (int i = 0; i < participated.size(); i++) {
                    append(activityBody, createParticipatedRoomRow(participated.get(i)), i < participated.size() - 1 ? 8 : 0);
                }
            }
        }
    }

    private JPanel createMyBubbleRow(BubbleDto bubble) {
        JPanel row = card(SURFACE, 18);
        row.setLayout(new BorderLayout(12, 0));
        pad(row, 14);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel copy = column();
        UiSession.Room linkedRoom = session.room(bubble.bubbleId());
        boolean ended = linkedRoom != null && linkedRoom.ended;
        boolean activeExpired = linkedRoom != null && !linkedRoom.ended
                && (bubble.status() != BubbleStatus.ALIVE || session.expired(linkedRoom));
        String statusText = ended ? "종료됨"
                : activeExpired ? "진행 중 (만료됨)"
                : bubble.status() == BubbleStatus.ALIVE ? "진행 중" : "만료됨";
        Color statusColor = ended || (!activeExpired && bubble.status() != BubbleStatus.ALIVE) ? MUTED : PURPLE;
        String categoryText = bubble.category() == null ? "" : " · " + bubble.category().getLabel();
        String modeText = bubble.method() == null ? "" : " · " + ConversationMode.fromMethod(bubble.method()).label();
        String openText = bubble.isOpen() ? " · 공개" : " · 비공개";
        append(copy, label(statusText + categoryText + modeText + openText, 11, statusColor), 4);
        append(copy, title(bubble.title(), 14), 4);
        String createdLabel = formatDateTime(bubble.createdAt());
        String meta = bubble.currentMemberCnt() + " / " + bubble.maxMemberCnt() + "명 · 공감 " + bubble.reactionCount()
                + (createdLabel.isEmpty() ? "" : " · 생성 " + createdLabel);
        append(copy, label(meta, 11, SUBTLE), 0);
        row.add(copy, BorderLayout.CENTER);

        if (linkedRoom != null && session.canOpen(linkedRoom)) {
            JButton enterBtn = button(linkedRoom.ended ? "기록 보기" : "대화로 이동", false,
                    () -> UiErrors.perform(this, () -> enterRoom.accept(linkedRoom.view)));
            JPanel east = panel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
            east.add(enterBtn);
            row.add(east, BorderLayout.EAST);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private JPanel createParticipatedRoomRow(UiSession.Room room) {
        JPanel row = card(SURFACE, 18);
        row.setLayout(new BorderLayout(12, 0));
        pad(row, 14);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel copy = column();
        String statusText = room.ended ? "종료됨" : session.expired(room) ? "진행 중 (만료됨)" : "진행 중";
        Color statusColor = room.ended ? MUTED : PURPLE;
        String categoryText = room.view.category() == null ? "" : " · " + room.view.category();
        String modeText = room.view.mode() == null ? "" : " · " + room.view.mode();
        append(copy, label(statusText + categoryText + modeText, 11, statusColor), 4);
        append(copy, title(room.view.title(), 14), 4);
        append(copy, label(room.people + " / " + room.view.capacity() + "명 · 공감 " + room.reactionCount, 11, SUBTLE), 0);
        row.add(copy, BorderLayout.CENTER);

        JButton enterBtn = button(room.ended ? "기록 보기" : "대화로 이동", false,
                () -> UiErrors.perform(this, () -> enterRoom.accept(room.view)));
        enterBtn.setEnabled(session.canOpen(room));
        JPanel east = panel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        east.add(enterBtn);
        row.add(east, BorderLayout.EAST);

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private void rebuildGameBody() {
        gameHistoryBody.removeAll();
        MyGameHistoryResponse stats = session.myGameStatistics(activeGameType);
        if (stats == null) {
            maxScoreValue.setText("—");
            totalScoreValue.setText("—");
            averageScoreValue.setText("—");
            appendEmptyRow(gameHistoryBody, signedIn ? "게임 기록을 불러오는 중이에요..." : "아직 플레이 기록이 없어요.");
            return;
        }
        maxScoreValue.setText(stats.maxScore() + "점");
        totalScoreValue.setText(stats.totalScore() + "점");
        averageScoreValue.setText(formatAverageScore(stats.averageScore()));

        List<GameResultDto> history = stats.history() == null ? List.of() : stats.history().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(GameResultDto::score).reversed()
                        .thenComparing(GameResultDto::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        if (history.isEmpty()) {
            appendEmptyRow(gameHistoryBody, "아직 플레이 기록이 없어요.");
            return;
        }
        for (int i = 0; i < history.size(); i++) {
            append(gameHistoryBody, createGameHistoryRow(i + 1, history.get(i)), i < history.size() - 1 ? 6 : 0);
        }
    }

    private static JPanel createGameHistoryRow(int rank, GameResultDto entry) {
        JPanel row = card(SURFACE, 16);
        row.setLayout(new BorderLayout(12, 0));
        pad(row, 12);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel left = panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(createGameHistoryRankBadge(rank));
        String timeText = formatDateTime(entry.createdAt());
        if (!timeText.isEmpty()) {
            left.add(label(timeText, 12, COPY));
        }
        row.add(left, BorderLayout.WEST);

        JLabel scoreLabel = title(entry.score() + "점", 13);
        scoreLabel.setForeground(PURPLE);
        JPanel east = panel(new GridBagLayout());
        east.add(scoreLabel);
        row.add(east, BorderLayout.EAST);

        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static JPanel createGameHistoryRankBadge(int rank) {
        Color bg = rank == 1 ? GOLD_BG : rank == 2 ? SILVER_BG : rank == 3 ? BRONZE_BG : RANK_OTHER_BG;
        Color fg = rank == 1 ? GOLD_INK : rank == 2 ? SILVER_INK : rank == 3 ? BRONZE_INK : SUBTLE;
        String text = switch (rank) {
            case 1 -> "최고 기록";
            case 2 -> "2등";
            case 3 -> "3등";
            default -> rank + "등";
        };
        JPanel badge = card(bg, 12, false);
        badge.setLayout(new BorderLayout());
        badge.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        JLabel badgeLabel = title(text, 11);
        badgeLabel.setForeground(fg);
        badge.add(badgeLabel, BorderLayout.CENTER);
        return badge;
    }

    private static void appendEmptyRow(JPanel container, String message) {
        JPanel empty = card(SURFACE, 18);
        empty.setLayout(new BorderLayout());
        pad(empty, 18);
        empty.setAlignmentX(Component.LEFT_ALIGNMENT);
        empty.add(label(message, 12, MUTED), BorderLayout.CENTER);
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, empty.getPreferredSize().height));
        append(container, empty, 0);
    }

    private static String formatAverageScore(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-6) {
            return Math.round(value) + "점";
        }
        return String.format("%.1f점", value);
    }

    private static String formatDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            return LocalDateTime.parse(raw).format(DISPLAY_DATE_TIME);
        } catch (DateTimeParseException e) {
            return raw;
        }
    }

    private static JPanel accountRow(String name, JLabel value) {
        JPanel row = panel(new BorderLayout(12, 0));
        JLabel key = label(name, 11, MUTED);
        key.setPreferredSize(new Dimension(76, key.getPreferredSize().height));
        key.setLabelFor(value);
        row.add(key, BorderLayout.WEST);
        row.add(value, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static String accountDate(String value) {
        if (value == null || value.isBlank()) return "—";
        try {
            LocalDate date = value.contains("T") ? LocalDateTime.parse(value).toLocalDate() : LocalDate.parse(value);
            return "%d년 %d월 %d일".formatted(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        } catch (DateTimeParseException e) {
            return value;
        }
    }

    private void characters() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        new CharacterPickerDialog(owner, session.character(), signedIn,
                value -> saveProfile.accept(CharacterChoice.at(value).profile())).setVisible(true);
    }

    private void changeNickname() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        new NicknameChangeDialog(owner, currentNickname, signedIn, saveNickname).setVisible(true);
    }

    private void changePassword() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        new PasswordChangeDialog(owner, signedIn, session).setVisible(true);
    }
}
