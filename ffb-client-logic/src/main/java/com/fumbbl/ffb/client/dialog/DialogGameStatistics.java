package com.fumbbl.ffb.client.dialog;

import com.fumbbl.ffb.FactoryType;
import com.fumbbl.ffb.client.DimensionProvider;
import com.fumbbl.ffb.client.FantasyFootballClient;
import com.fumbbl.ffb.dialog.DialogId;
import com.fumbbl.ffb.mechanics.GameMechanic;
import com.fumbbl.ffb.mechanics.Mechanic;
import com.fumbbl.ffb.model.*;
import com.fumbbl.ffb.util.StringTool;

import com.fumbbl.ffb.client.ui.swing.JTabbedPane;

import javax.swing.*;
import javax.swing.event.InternalFrameEvent;
import java.awt.*;

public class DialogGameStatistics extends Dialog {

	private static final String _FONT_BOLD_CLOSE = "</b></font>";
	private String fontBoldOpen;
	private String fontLargeBoldOpen;
	private String fontBlueBoldOpen;
	private String fontLargeBlueBoldOpen;
	private String fontRedBoldOpen;
	private String fontLargeRedBoldOpen;

	private final JEditorPane comparisonEditor;
	private final JEditorPane homeEditor;
	private final JEditorPane awayEditor;
	private final JTabbedPane fTabbedPane;

	private double renderedScale;

	private static final String _BACKGROUND_COLOR_SPP = "#e0e0e0";
	private static final String _BACKGROUND_COLOR_TOTAL_SPP = "#c0c0c0";

	public DialogGameStatistics(FantasyFootballClient pClient) {

		super(pClient, "Game Statistics", true);

		comparisonEditor = createEditorPane();
		homeEditor = createEditorPane();
		awayEditor = createEditorPane();

		renderContent();

		JScrollPane teamComparisonPane = new JScrollPane(comparisonEditor);
		JScrollPane teamHomePane = new JScrollPane(homeEditor);
		JScrollPane teamAwayPane = new JScrollPane(awayEditor);

		fTabbedPane = new JTabbedPane(
				getClient().getUserInterface().getUiDimensionProvider());

		fTabbedPane.addTab("Team Comparison", teamComparisonPane);
		fTabbedPane.addTab("<html><font color=\"#ff0000\">Details Home Team</font></html>", teamHomePane);
		fTabbedPane.addTab("<html><font color=\"#0000ff\">Details Away Team</font></html>", teamAwayPane);

		JPanel infoPanel = new JPanel();
		infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.X_AXIS));
		infoPanel.add(fTabbedPane);

		getContentPane().setLayout(new BoxLayout(getContentPane(), BoxLayout.Y_AXIS));
		getContentPane().add(infoPanel);

		pack();
		positionDialog();
	}

	public DialogId getId() {
		return DialogId.GAME_STATISTICS;
	}

	public void internalFrameClosing(InternalFrameEvent pE) {
		if (getCloseListener() != null) {
			getCloseListener().dialogClosed(this);
		}
	}

	private JEditorPane createEditorPane() {
		JEditorPane editorPane = new JEditorPane();
		editorPane.setEditable(false);
		editorPane.setContentType("text/html");
		return editorPane;
	}

	private void renderContent() {
		DimensionProvider dimensionProvider = getClient().getUserInterface().getUiDimensionProvider();

		fontBoldOpen = "<font face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(9) + "px\"><b>";
		fontLargeBoldOpen = "<font face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(13) + "px\"><b>";
		fontBlueBoldOpen = "<font color=\"#0000ff\" face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(9) + "px\"><b>";
		fontLargeBlueBoldOpen = "<font color=\"#0000ff\" face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(13) + "px\"><b>";
		fontRedBoldOpen = "<font color=\"#ff0000\" face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(9) + "px\"><b>";
		fontLargeRedBoldOpen = "<font color=\"#ff0000\" face=\"Sans Serif\" style=\"font-size:" + dimensionProvider.scale(13) + "px\"><b>";

		Game game = getClient().getGame();

		renderTeamComparison();
		renderTeam(homeEditor, game.getTeamHome());
		renderTeam(awayEditor, game.getTeamAway());

		renderedScale = dimensionProvider.effectiveScale();
	}

	private void renderTeamComparison() {

		Game game = getClient().getGame();
		GameResult gameResult = game.getGameResult();
		GameMechanic gameMechanic = (GameMechanic) game.getFactory(FactoryType.Factory.MECHANIC).forName(Mechanic.Type.GAME.name());
		StringBuilder statistics = new StringBuilder();
		statistics.append("<html>\n");
		statistics.append("<body>\n");
		statistics.append(fontLargeBoldOpen).append("Team Comparison").append(_FONT_BOLD_CLOSE).append("<br/>\n");
		statistics.append("<br/>\n");
		statistics.append("<table border=\"1\" cellspacing=\"0\">\n");
		statistics.append("<tr>\n");
		statistics.append("  <td></td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen).append(game.getTeamHome().getName())
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen).append(game.getTeamAway().getName())
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Team Value").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(StringTool.formatThousands(gameResult.getTeamResultHome().getTeamValue() / 1000)).append("k")
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(StringTool.formatThousands(gameResult.getTeamResultAway().getTeamValue() / 1000)).append("k")
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Completions").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalCompletions()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalCompletions()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Landings").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalLandings()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalLandings()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Touchdowns").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().getScore()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().getScore()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Deflections").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
			.append(gameResult.getTeamResultHome().totalDeflections()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
			.append(gameResult.getTeamResultAway().totalDeflections()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Interceptions").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalInterceptions()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalInterceptions()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Casualties").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalCasualties()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalCasualties()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Earned SPPs").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalEarnedSpps()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalEarnedSpps()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Suffered Injuries")
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen);
		statistics.append(gameResult.getTeamResultHome().getBadlyHurtSuffered());
		statistics.append(" / ").append(gameResult.getTeamResultHome().getSeriousInjurySuffered());
		statistics.append(" / ").append(gameResult.getTeamResultHome().getRipSuffered());
		statistics.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen);
		statistics.append(gameResult.getTeamResultAway().getBadlyHurtSuffered());
		statistics.append(" / ").append(gameResult.getTeamResultAway().getSeriousInjurySuffered());
		statistics.append(" / ").append(gameResult.getTeamResultAway().getRipSuffered());
		statistics.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Passing").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalPassing()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalPassing()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Carried Ball").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalRushing()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalRushing()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Blocks").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().totalBlocks()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().totalBlocks()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Fouls").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
			.append(gameResult.getTeamResultHome().totalFouls()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
			.append(gameResult.getTeamResultAway().totalFouls()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append(gameMechanic.fanModificationName()).append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		StringBuilder fanFactorHome = new StringBuilder();
		fanFactorHome.append(gameMechanic.fans(game.getTeamHome()));
		int fanModifierHome = gameMechanic.fanModification(gameResult.getTeamResultHome());
		appendFanModifier(statistics, fanFactorHome, fanModifierHome, fontRedBoldOpen);
		StringBuilder fanFactorAway = new StringBuilder();
		fanFactorAway.append(gameMechanic.fans(game.getTeamAway()));
		int fanModifierAway = gameMechanic.fanModification(gameResult.getTeamResultAway());
		appendFanModifier(statistics, fanFactorAway, fanModifierAway, fontBlueBoldOpen);
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Assistant Coaches")
			.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
			.append(game.getTeamHome().getAssistantCoaches()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
			.append(game.getTeamAway().getAssistantCoaches()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Cheerleaders").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen).append(game.getTeamHome().getCheerleaders())
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(game.getTeamAway().getCheerleaders()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Spectators").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
				.append(gameResult.getTeamResultHome().getSpectators()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
				.append(gameResult.getTeamResultAway().getSpectators()).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		statistics.append("<tr>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append(gameMechanic.audienceName()).append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
			.append(gameMechanic.audience(gameResult.getTeamResultHome())).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
			.append(gameMechanic.audience(gameResult.getTeamResultAway())).append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("</tr>\n");
		if ((gameResult.getTeamResultHome().getWinnings() > 0) || (gameResult.getTeamResultAway().getWinnings() > 0)) {
			statistics.append("<tr>\n");
			statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Winnings").append(_FONT_BOLD_CLOSE)
					.append("</td>\n");
			statistics.append("  <td align=\"right\">").append(fontRedBoldOpen)
					.append(gameResult.getTeamResultHome().getWinnings()).append(_FONT_BOLD_CLOSE).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen)
					.append(gameResult.getTeamResultAway().getWinnings()).append(_FONT_BOLD_CLOSE).append("</td>\n");
			statistics.append("</tr>\n");
		}
		statistics.append("</table>\n");
		statistics.append("</body>\n");
		statistics.append("</html>");

		comparisonEditor.setText(statistics.toString());
		comparisonEditor.setCaretPosition(0);

	}

	private void appendFanModifier(StringBuilder statistics, StringBuilder fanFactor, int fanModifier, String fontBlueBoldOpen) {
		if (fanModifier > 0) {
			fanFactor.append(" + ").append(fanModifier);
		}
		if (fanModifier < 0) {
			fanFactor.append(" - ").append(Math.abs(fanModifier));
		}
		statistics.append("  <td align=\"right\">").append(fontBlueBoldOpen).append(fanFactor)
			.append(_FONT_BOLD_CLOSE).append("</td>\n");
	}

	private void renderTeam(JEditorPane teamPane, Team pTeam) {

		Game game = getClient().getGame();
		GameResult gameResult = game.getGameResult();
		boolean homeTeam = (game.getTeamHome() == pTeam);

		StringBuilder statistics = new StringBuilder();
		statistics.append("<html>\n");
		statistics.append("<body>\n");
		statistics.append(homeTeam ? fontLargeRedBoldOpen : fontLargeBlueBoldOpen).append(pTeam.getName())
				.append(_FONT_BOLD_CLOSE).append("<br/>\n");
		statistics.append("<br/>\n");
		statistics.append("<table border=\"1\" cellspacing=\"0\">\n");
		// Player Cps TDs Int Cas MVP SPP Pass Rush Blocks Fouls
		statistics.append("<tr>\n");
		statistics.append("  <td colspan=\"2\" align=\"left\">").append(fontBoldOpen).append("Player")
			.append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Turns").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Cps").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Cps+").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
  		.append(fontBoldOpen).append("Land").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("TDs").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Def").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Int").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Cas").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("Cas+").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(fontBoldOpen).append("DC").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
			.append(fontBoldOpen).append("MVP").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_TOTAL_SPP).append("\">")
			.append(fontBoldOpen).append("SPP").append(_FONT_BOLD_CLOSE).append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Pass").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Rush").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Blocks").append(_FONT_BOLD_CLOSE)
			.append("</td>\n");
		statistics.append("  <td align=\"right\">").append(fontBoldOpen).append("Fouls").append(_FONT_BOLD_CLOSE)
				.append("</td>\n");
		statistics.append("</tr>\n");
		for (Player<?> player : pTeam.getPlayers()) {
			PlayerResult playerResult = gameResult.getPlayerResult(player);
			statistics.append("<tr>\n");
			statistics.append("  <td align=\"right\">").append(fontBoldOpen).append(player.getNr())
				.append(_FONT_BOLD_CLOSE).append("</td>\n");
			statistics.append("  <td align=\"left\">").append(homeTeam ? fontRedBoldOpen : fontBlueBoldOpen)
				.append(player.getName()).append(_FONT_BOLD_CLOSE).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(formatPlayerStat(playerResult.getTurnsPlayed()))
				.append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getCompletions())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getCompletionsWithAdditionalSpp())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
  			.append(formatPlayerStat(playerResult.getLandings())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getTouchdowns())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getDeflections())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getInterceptions())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getCasualties())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getCasualtiesWithAdditionalSpp())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
					.append(formatPlayerStat(playerResult.getCatchesWithAdditionalSpp())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_SPP).append("\">")
				.append(formatPlayerStat(playerResult.getPlayerAwards())).append("</td>\n");
			statistics.append("  <td align=\"right\" bgcolor=\"").append(_BACKGROUND_COLOR_TOTAL_SPP).append("\">")
				.append(formatPlayerStat(playerResult.totalEarnedSpps())).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(formatPlayerStat(playerResult.getPassing())).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(formatPlayerStat(playerResult.getRushing())).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(formatPlayerStat(playerResult.getBlocks())).append("</td>\n");
			statistics.append("  <td align=\"right\">").append(formatPlayerStat(playerResult.getFouls())).append("</td>\n");
			statistics.append("</tr>\n");
		}
		statistics.append("</table>\n");
		statistics.append("</p>\n");
		statistics.append("</body>\n");
		statistics.append("</html>");

		teamPane.setText(statistics.toString());
		teamPane.setCaretPosition(0);

	}

	private String formatPlayerStat(int pPlayerStat) {
		StringBuilder formattedStat = new StringBuilder();
		if (pPlayerStat != 0) {
			formattedStat.append(fontBoldOpen).append(pPlayerStat).append(_FONT_BOLD_CLOSE);
		} else {
			formattedStat.append("&nbsp;");
		}
		return formattedStat.toString();
	}

	@Override
	protected void positionDialog() {
		Dimension dialogSize = getSize();
		Rectangle layoutBounds = getClient().getUserInterface().getLayoutBounds();

		setLocation(
				layoutBounds.x + (layoutBounds.width - dialogSize.width) / 2,
				layoutBounds.y + (layoutBounds.height - dialogSize.height) / 2);
	}

	@Override
	public void updateScale() {
		DimensionProvider dimensionProvider = getClient().getUserInterface().getUiDimensionProvider();

		if (renderedScale != dimensionProvider.effectiveScale()) {
			renderContent();
		}

		super.updateScale();
	}

	@Override
	public void pack() {
		DimensionProvider dimensionProvider = getClient().getUserInterface().getUiDimensionProvider();
		Rectangle layoutBounds = getClient().getUserInterface().getLayoutBounds();

		int offset = dimensionProvider.scale(150);

		fTabbedPane.setPreferredSize(null);

		fTabbedPane.setPreferredSize(new Dimension(
				fTabbedPane.getPreferredSize().width,
				Math.max(0, layoutBounds.height - offset)));

		super.pack();
	}

}
