package bubbling.client.ui.game;

import bubbling.client.ui.dialog.NotificationCards;
import bubbling.client.ui.model.CharacterChoice;
import bubbling.client.ui.model.UiSession;
import bubbling.client.ui.style.UiButtons;
import bubbling.common.dto.game.GameRankingResponse;
import bubbling.common.dto.game.MyGameHistoryResponse;
import bubbling.common.enums.GameType;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.Objects;

import static bubbling.client.ui.style.Styles.*;

/** Coordinates card navigation, active game timers, ranking views, and notifications inside GameFrame. */
public final class GameView extends JPanel {
    private static final String LOBBY = "LOBBY";
    private static final String GUIDE = "GUIDE";
    private static final String RANKING = "RANKING";
    private static final String DINO = "DINO";
    private static final String CATCH = "CATCH";

    private final CardLayout cards = new CardLayout();
    private final UiSession session;
    private final Runnable onCloseWindow;
    private final GameLobbyPanel lobbyPanel;
    private final GameGuidePanel guidePanel;
    private final GameRankingPanel rankingPanel;
    private final DinoRunGamePanel dinoPanel;
    private final CatchFavoriteGamePanel catchPanel;

    private CharacterChoice selectedCharacter;
    private GameType activeGame;

    public GameView(UiSession session) {
        this(session, () -> {});
    }

    public GameView(UiSession session, Runnable onCloseWindow) {
        this.session = Objects.requireNonNull(session);
        this.onCloseWindow = Objects.requireNonNull(onCloseWindow);
        setLayout(cards);
        selectedCharacter = CharacterChoice.at(session.character());

        lobbyPanel = new GameLobbyPanel(
                session,
                this::startGame,
                this::showGuide,
                this::showRanking,
                this::selectCharacter,
                this::closeWindow);
        guidePanel = new GameGuidePanel(this::showLobby, this::startGame, this::closeWindow);
        rankingPanel = new GameRankingPanel(session, this::showLobby, this::startGame, this::closeWindow);
        dinoPanel = new DinoRunGamePanel(session, () -> showRanking(GameType.DINOSAUR_RUN),
                this::showLobby, this::closeWindow);
        catchPanel = new CatchFavoriteGamePanel(session, this::selectCharacter,
                () -> showRanking(GameType.CATCH_FAVORITE), this::showLobby, this::closeWindow);

        lobbyPanel.setSelectedCharacter(selectedCharacter);
        catchPanel.setCharacter(selectedCharacter);

        add(lobbyPanel, LOBBY);
        add(guidePanel, GUIDE);
        add(rankingPanel, RANKING);
        add(dinoPanel, DINO);
        add(catchPanel, CATCH);
        cards.show(this, LOBBY);
    }

    static JButton exitButton(Runnable onClose) {
        JButton exit = UiButtons.softFlat("닫기", DANGER_BG, DANGER_INK, DANGER_HOVER_BG, onClose);
        exit.getAccessibleContext().setAccessibleName("닫기");
        return exit;
    }

    static JPanel header(String heading, String subtitle, Runnable onCloseWindow) {
        JPanel row = panel(new BorderLayout(12, 0));
        JPanel copy = column();
        append(copy, title(heading, 22), 4);
        append(copy, label(subtitle, 12, SUBTLE), 0);
        row.add(copy, BorderLayout.CENTER);
        JPanel topActions = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.add(exitButton(onCloseWindow));
        row.add(topActions, BorderLayout.EAST);
        GameFrame.installDragHandle(row);
        return row;
    }

    static JPanel footer(JComponent left, JButton... rightActions) {
        JPanel footer = panel(new BorderLayout());
        if (left != null) {
            footer.add(left, BorderLayout.WEST);
        }
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        for (JButton action : rightActions) {
            if (action != null) {
                actions.add(action);
            }
        }
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    public void closeWindow() {
        stopAllGames();
        onCloseWindow.run();
    }

    public void showLobby() {
        stopAllGames();
        activeGame = null;
        lobbyPanel.refreshBestScores();
        cards.show(this, LOBBY);
    }

    public void showGuide(GameType focusGame) {
        stopAllGames();
        activeGame = null;
        guidePanel.showGame(focusGame);
        cards.show(this, GUIDE);
    }

    public void showRanking(GameType focusGame) {
        stopAllGames();
        activeGame = null;
        cards.show(this, RANKING);
        rankingPanel.open(focusGame);
    }

    public void refreshBestScores() {
        session.requestMyGameStatistics(GameType.DINOSAUR_RUN);
        session.requestMyGameStatistics(GameType.CATCH_FAVORITE);
    }

    public void onMyGameStatisticsLoaded(MyGameHistoryResponse response) {
        lobbyPanel.refreshBestScores();
        dinoPanel.syncBestScore();
        catchPanel.syncBestScore();
    }

    public void onRankingLoaded(GameType gameType, GameRankingResponse response) {
        lobbyPanel.refreshBestScores();
        dinoPanel.syncBestScore();
        catchPanel.syncBestScore();
        rankingPanel.applyRanking(gameType, response);
    }

    public void startGame(GameType gameType) {
        stopAllGames();
        activeGame = Objects.requireNonNull(gameType);
        if (gameType == GameType.DINOSAUR_RUN) {
            cards.show(this, DINO);
            dinoPanel.syncBestScore();
            dinoPanel.startNewRound();
        } else {
            cards.show(this, CATCH);
            catchPanel.syncBestScore();
            catchPanel.startNewRound(selectedCharacter);
        }
    }

    public void selectCharacter(CharacterChoice choice) {
        selectedCharacter = choice == null ? CharacterChoice.BUNNY : choice;
        lobbyPanel.setSelectedCharacter(selectedCharacter);
        catchPanel.setCharacter(selectedCharacter);
    }

    public void syncProfileCharacter(CharacterChoice choice) {
        if (!dinoPanel.isRunning() && !catchPanel.isRunning()) {
            selectCharacter(choice);
        }
    }

    public void onResultSaved() {
        lobbyPanel.refreshBestScores();
        if (activeGame == GameType.DINOSAUR_RUN) {
            dinoPanel.markResultSaved();
            dinoPanel.syncBestScore();
        } else if (activeGame == GameType.CATCH_FAVORITE) {
            catchPanel.markResultSaved();
            catchPanel.syncBestScore();
        }
        NotificationCards.info(this, "점수 저장 완료", "게임 결과가 서버에 기록되었어요.");
    }

    public void stopAllGames() {
        dinoPanel.stopGame();
        catchPanel.stopGame();
    }
}
