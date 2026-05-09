package com.softwareedu.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.softwareedu.mobile.ProgressionModels.DashboardState;
import com.softwareedu.mobile.ProgressionModels.LearningTrack;
import com.softwareedu.mobile.ProgressionModels.Mission;
import com.softwareedu.mobile.ProgressionModels.RankNode;
import com.softwareedu.mobile.ui.LearningPathMapView;
import com.softwareedu.mobile.ui.ProgressBarView;
import com.softwareedu.mobile.ui.SystemBackgroundView;
import com.softwareedu.mobile.ui.SystemButton;
import com.softwareedu.mobile.ui.SystemPanel;
import com.softwareedu.mobile.ui.SystemTheme;

public class MainActivity extends Activity {
    private enum Screen { HOME, ROADMAP, QUEST, SKILLS, REWARD, RETRY }

    private DashboardState state;
    private ApiProgressionRepository repository;
    private FrameLayout root;
    private Screen screen = Screen.HOME;
    private int questStage = 0;
    private String statusMessage = "";

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ProgressionModels.DemoProgressionRepository demo = new ProgressionModels.DemoProgressionRepository();
        repository = new ApiProgressionRepository(BuildConfig.PROGRESSION_API_BASE_URL, demo);
        state = repository.currentDashboard();
        getWindow().setStatusBarColor(SystemTheme.BG);
        getWindow().setNavigationBarColor(SystemTheme.BG);

        root = new FrameLayout(this);
        setContentView(root);
        render();
        repository.fetchDashboard((value, error) -> {
            state = value;
            statusMessage = error == null ? "Backend sync ready" : "Preview mode: backend unavailable";
            if (screen == Screen.HOME) render();
        });
    }

    private void render() {
        root.removeAllViews();
        root.addView(new SystemBackgroundView(this), new FrameLayout.LayoutParams(-1, -1));
        root.addView(buildScreen(), new FrameLayout.LayoutParams(-1, -1));
    }

    private LinearLayout buildScreen() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(18), dp(28), dp(18), dp(10));

        TextView header = SystemPanel.label(this, "SYSTEM // SOFTWARE EDUCATION", 13, SystemTheme.CYAN, true);
        header.setGravity(Gravity.CENTER);
        shell.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(ScrollView.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipToPadding(false);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        switch (screen) {
            case ROADMAP:
                content.addView(roadmapPanel());
                break;
            case QUEST:
                content.addView(questStagePanel());
                break;
            case SKILLS:
                content.addView(skillsPanel());
                break;
            case REWARD:
                content.addView(rewardPanel());
                break;
            case RETRY:
                content.addView(retryPanel());
                break;
            case HOME:
            default:
                content.addView(homePanel());
                addGap(content, 14);
                content.addView(dashboardPanel());
                break;
        }
        addGap(content, 18);

        shell.addView(bottomNav(), new LinearLayout.LayoutParams(-1, dp(64)));
        return shell;
    }

    private SystemPanel homePanel() {
        SystemPanel panel = new SystemPanel(this, "SYSTEM AWAKENING");
        panel.addText("Choose your learning track", 24, SystemTheme.TEXT, true).setGravity(Gravity.CENTER);
        panel.addText("Pick one path. The app will unlock a staged roadmap instead of dumping a long quest page.", 15, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        for (LearningTrack track : state.tracks) panel.addView(trackCard(track));
        if (!statusMessage.isEmpty()) panel.addText(statusMessage, 13, SystemTheme.CYAN, false).setGravity(Gravity.CENTER);
        return panel;
    }

    private SystemPanel dashboardPanel() {
        SystemPanel panel = new SystemPanel(this, "DAILY QUEST DASHBOARD");
        panel.addText(state.activePathTitle, 16, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        panel.addText(state.rankLabel, 22, SystemTheme.TEXT, true).setGravity(Gravity.CENTER);
        LinearLayout chips = row();
        chips.addView(chip(state.xpLabel, SystemTheme.CYAN), new LinearLayout.LayoutParams(0, dp(44), 1));
        chips.addView(chip(state.streakLabel, SystemTheme.GOLD), new LinearLayout.LayoutParams(0, dp(44), 1));
        panel.addView(chips);
        ProgressBarView progress = new ProgressBarView(this);
        progress.setBackendPercent(state.rankProgressPercent);
        panel.addView(progress, new LinearLayout.LayoutParams(-1, dp(16)));
        panel.addText("Next quest is split into stages, so each tap has a visible result.", 13, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        panel.addView(button("Open Quest", SystemButton.Variant.PRIMARY));
        return panel;
    }

    private SystemPanel questStagePanel() {
        Mission m = state.nextMission;
        String[] labels = {"STAGE 1 / 3 · Briefing", "STAGE 2 / 3 · Action", "STAGE 3 / 3 · Verification"};
        SystemPanel panel = new SystemPanel(this, labels[Math.max(0, Math.min(questStage, 2))]);
        panel.addText(m.title, 22, SystemTheme.TEXT, true).setGravity(Gravity.CENTER);
        panel.addText(m.objective, 16, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        addStageProgress(panel);

        if (questStage == 0) {
            panel.addText("Reward: " + m.reward, 15, SystemTheme.GOLD, true).setGravity(Gravity.CENTER);
            panel.addText("Estimate: " + m.estimatedMinutes + " min · Status: " + m.status, 14, SystemTheme.CYAN, false).setGravity(Gravity.CENTER);
            panel.addView(stageCard("Briefing", safeChecklistItem(m, 0), "Start when you understand the goal."));
            panel.addView(button("Start Stage", SystemButton.Variant.PRIMARY));
        } else if (questStage == 1) {
            panel.addView(stageCard("Action", safeChecklistItem(m, 1), "Do one focused task. No long page, no auto-jumping scroll."));
            panel.addView(button("Next Stage", SystemButton.Variant.PRIMARY));
            panel.addView(button("Need Help", SystemButton.Variant.SECONDARY));
        } else {
            panel.addView(stageCard("Verification", safeChecklistItem(m, 2), "Submit the configured check. Backend remains authoritative."));
            panel.addText("Verification: " + m.requirement, 13, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
            panel.addView(button("Complete Quest", SystemButton.Variant.PRIMARY));
            panel.addView(button("Retry Stage", SystemButton.Variant.SECONDARY));
        }
        return panel;
    }

    private void addStageProgress(SystemPanel panel) {
        LinearLayout stages = row();
        for (int i = 0; i < 3; i++) {
            int color = i == questStage ? SystemTheme.CYAN : i < questStage ? SystemTheme.GREEN : SystemTheme.TEXT_MUTED;
            stages.addView(chip("Stage " + (i + 1), color), new LinearLayout.LayoutParams(0, dp(44), 1));
        }
        panel.addView(stages);
    }

    private LinearLayout stageCard(String title, String body, String hint) {
        LinearLayout card = innerCard();
        card.addView(centered(title, 18, SystemTheme.CYAN, true));
        card.addView(centered(body, 16, SystemTheme.TEXT, false));
        card.addView(centered(hint, 13, SystemTheme.TEXT_MUTED, false));
        return card;
    }

    private String safeChecklistItem(Mission m, int index) {
        if (m.checklist != null && index >= 0 && index < m.checklist.size()) return m.checklist.get(index);
        return index == 0 ? "Review the quest objective" : index == 1 ? "Complete the current action" : "Confirm the result";
    }

    private LinearLayout roadmapPanel() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(resourceHud());
        addGap(wrap, 10);

        SystemPanel banner = new SystemPanel(this, "SECTION 1, RANK E");
        banner.addText(state.nextMission.title, 22, SystemTheme.TEXT, true).setGravity(Gravity.CENTER);
        banner.addText("Tap the glowing node or Start Next Lesson. Locked nodes explain what to clear next.", 13, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        banner.addView(button("Start Next Lesson", SystemButton.Variant.PRIMARY));
        if (!statusMessage.isEmpty()) banner.addText(statusMessage, 13, SystemTheme.CYAN, false).setGravity(Gravity.CENTER);
        wrap.addView(banner);
        addGap(wrap, 8);

        LearningPathMapView map = new LearningPathMapView(this);
        map.setNodes(state.roadmap);
        map.setOnNodeTapListener(this::handlePathNodeTap);
        wrap.addView(map, new LinearLayout.LayoutParams(-1, dp(840)));
        return wrap;
    }

    private LinearLayout resourceHud() {
        LinearLayout hud = row();
        hud.setPadding(0, dp(8), 0, dp(2));
        hud.addView(chip("▰ 29", SystemTheme.GOLD), new LinearLayout.LayoutParams(0, dp(48), 1));
        hud.addView(chip("◆ 524", SystemTheme.CYAN), new LinearLayout.LayoutParams(0, dp(48), 1));
        hud.addView(chip("⚡ 25", 0xFFFF77D6), new LinearLayout.LayoutParams(0, dp(48), 1));
        return hud;
    }

    private SystemPanel skillsPanel() {
        SystemPanel panel = new SystemPanel(this, "SKILLS / STATS");
        LinearLayout row = row();
        row.addView(chip("API Basics · locked", SystemTheme.CYAN), new LinearLayout.LayoutParams(0, dp(48), 1));
        row.addView(chip("Angular UI · queued", SystemTheme.GREEN), new LinearLayout.LayoutParams(0, dp(48), 1));
        panel.addView(row);
        panel.addText("Skill unlock and upgrade states are display-only from backend SkillProgressDto.", 14, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        panel.addView(button("Back to Quest", SystemButton.Variant.PRIMARY));
        return panel;
    }

    private SystemPanel rewardPanel() {
        SystemPanel panel = new SystemPanel(this, "REWARD NOTICE");
        panel.addText("Quest Clear", 24, SystemTheme.GREEN, true).setGravity(Gravity.CENTER);
        panel.addText(state.nextMission.reward, 18, SystemTheme.GOLD, true).setGravity(Gravity.CENTER);
        panel.addText("Next mission preview appears when CompleteMissionResponseDto.NextAction is returned.", 14, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        panel.addView(button("Continue", SystemButton.Variant.PRIMARY));
        return panel;
    }

    private SystemPanel retryPanel() {
        SystemPanel panel = new SystemPanel(this, "SYSTEM NOTICE");
        panel.addText("Almost there", 24, SystemTheme.TEXT, true).setGravity(Gravity.CENTER);
        panel.addText("Review the short hint, retry the current stage, and keep your streak protected today.", 16, SystemTheme.TEXT_MUTED, false).setGravity(Gravity.CENTER);
        panel.addView(stageCard("Hint", "Check the endpoint response shape", "Then return to the verification stage."));
        panel.addView(button("Retry Stage", SystemButton.Variant.SECONDARY));
        return panel;
    }

    private LinearLayout trackCard(LearningTrack track) {
        LinearLayout card = innerCard();
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> {
            statusMessage = "Selecting " + track.title + "…";
            render();
            repository.selectPath(track.pathId, "android_app", null, (value, error) -> {
                state = value;
                statusMessage = error == null ? "Track selected" : "Preview mode: track tap works, backend unavailable";
                screen = Screen.ROADMAP;
                render();
            });
        });
        card.addView(centered(track.title, 17, SystemTheme.TEXT, true));
        card.addView(centered(track.subtitle, 14, SystemTheme.TEXT_MUTED, false));
        card.addView(centered(track.difficulty.toUpperCase(), 12, SystemTheme.CYAN, true));
        return card;
    }

    private void handlePathNodeTap(RankNode node) {
        if (node.state == RankNode.State.CURRENT) {
            statusMessage = "Opening " + node.goal + "…";
            screen = Screen.QUEST;
            questStage = 0;
        } else if (node.state == RankNode.State.COMPLETED) {
            statusMessage = node.goal + " already cleared. Continue to the next glowing node.";
        } else if (node.state == RankNode.State.GATED) {
            statusMessage = "Challenge gate locked. Clear earlier lessons first.";
        } else {
            statusMessage = "Locked. Finish the current glowing lesson to unlock this node.";
        }
        render();
    }

    private TextView chip(String text, int color) {
        TextView v = centered(text, 13, color, true);
        v.setMinHeight(dp(44));
        return v;
    }

    private SystemButton button(String text, SystemButton.Variant variant) {
        SystemButton btn = new SystemButton(this, text, variant);
        btn.setAllCaps(false);
        btn.setOnClickListener(v -> handleButton(text));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(54));
        lp.topMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void handleButton(String text) {
        if ("Start Next Lesson".equals(text)) {
            screen = Screen.QUEST;
            questStage = 0;
            statusMessage = "Opening next lesson…";
            render();
            return;
        }
        if ("Open Quest".equals(text) || "Back to Quest".equals(text)) {
            screen = Screen.QUEST;
            questStage = 0;
            statusMessage = "Opening quest…";
            render();
            repository.fetchMissionDetail(state.nextMission.missionId, (mission, error) -> {
                state = withMission(mission);
                statusMessage = error == null ? "Quest loaded" : "Preview quest loaded";
                screen = Screen.QUEST;
                render();
            });
            return;
        }
        if ("Start Stage".equals(text)) {
            repository.startMission(state.nextMission.missionId, (mission, error) -> {
                state = withMission(mission);
                questStage = 1;
                statusMessage = error == null ? "Stage started" : "Preview stage started";
                screen = Screen.QUEST;
                render();
            });
            return;
        }
        if ("Next Stage".equals(text)) {
            questStage = 2;
            statusMessage = "Verification stage ready";
            screen = Screen.QUEST;
            render();
            return;
        }
        if ("Need Help".equals(text)) {
            screen = Screen.RETRY;
            render();
            return;
        }
        if ("Complete Quest".equals(text)) {
            repository.completeMission(state.nextMission.missionId, state.nextMission.estimatedMinutes * 60, (value, error) -> {
                state = value;
                screen = error == null ? Screen.REWARD : Screen.RETRY;
                statusMessage = error == null ? "Quest completed" : "Could not complete against backend";
                render();
            });
            return;
        }
        if ("Retry Stage".equals(text)) {
            screen = Screen.QUEST;
            questStage = 2;
            statusMessage = "Retry verification";
            render();
            return;
        }
        if ("Continue".equals(text)) {
            screen = Screen.HOME;
            questStage = 0;
            render();
        }
    }

    private DashboardState withMission(Mission mission) {
        return new DashboardState(state.learnerName, state.activePathTitle, state.rankLabel, state.xpLabel, state.streakLabel, state.rankProgressPercent, state.tracks, state.roadmap, mission);
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = row();
        nav.setGravity(Gravity.CENTER);
        nav.addView(navItem("Home", Screen.HOME, screen == Screen.HOME), new LinearLayout.LayoutParams(0, -1, 1));
        nav.addView(navItem("Quest", Screen.QUEST, screen == Screen.QUEST), new LinearLayout.LayoutParams(0, -1, 1));
        nav.addView(navItem("Rank", Screen.ROADMAP, screen == Screen.ROADMAP), new LinearLayout.LayoutParams(0, -1, 1));
        nav.addView(navItem("Skills", Screen.SKILLS, screen == Screen.SKILLS), new LinearLayout.LayoutParams(0, -1, 1));
        return nav;
    }

    private TextView navItem(String label, Screen target, boolean active) {
        TextView v = chip(label, active ? SystemTheme.CYAN : SystemTheme.TEXT_MUTED);
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> { screen = target; render(); });
        return v;
    }

    private LinearLayout innerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setMinimumHeight(dp(72));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(SystemTheme.PANEL_DARK);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0x6643E7FF);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView centered(String text, int sp, int color, boolean bold) {
        TextView v = SystemPanel.label(this, text, sp, color, bold);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(4), 0, dp(4));
        return row;
    }

    private void addGap(LinearLayout layout, int dp) {
        android.view.View gap = new android.view.View(this);
        layout.addView(gap, new LinearLayout.LayoutParams(1, dp(dp)));
    }

    private int dp(float value) { return SystemTheme.dp(this, value); }
}
