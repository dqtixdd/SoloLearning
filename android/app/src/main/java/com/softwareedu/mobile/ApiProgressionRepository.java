package com.softwareedu.mobile;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.softwareedu.mobile.ProgressionModels.DashboardState;
import com.softwareedu.mobile.ProgressionModels.LearningTrack;
import com.softwareedu.mobile.ProgressionModels.Mission;
import com.softwareedu.mobile.ProgressionModels.RankNode;

/**
 * Minimal backend integration for the authoritative progression API.
 *
 * The repository maps backend DTOs into display models only; Android never derives rank,
 * XP, mission status, unlocks, or completion truth locally. Demo data remains available
 * as a resilient preview fallback when the API is unavailable in local builds.
 */
public final class ApiProgressionRepository implements ProgressionModels.ProgressionRepository {
    public interface ResultCallback<T> { void onResult(T value, Exception error); }

    private final String baseUrl;
    private final ProgressionModels.DemoProgressionRepository fallback;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public ApiProgressionRepository(String baseUrl, ProgressionModels.DemoProgressionRepository fallback) {
        this.baseUrl = stripTrailingSlash(baseUrl);
        this.fallback = fallback;
    }

    @Override public DashboardState currentDashboard() {
        return fallback.currentDashboard();
    }

    public void fetchDashboard(ResultCallback<DashboardState> callback) {
        if (BuildConfig.OFFLINE_DEMO_MODE) {
            main.post(() -> callback.onResult(fallback.currentDashboard(), new IllegalStateException("offline demo mode")));
            return;
        }
        executor.execute(() -> {
            try {
                List<LearningTrack> tracks = getLearningPaths();
                JSONObject dashboard = requestJson("GET", "/api/learners/me/dashboard", null);
                DashboardState state = mapDashboard(dashboard, tracks);
                main.post(() -> callback.onResult(state, null));
            } catch (Exception e) {
                DashboardState demo = fallback.currentDashboard();
                main.post(() -> callback.onResult(demo, e));
            }
        });
    }

    public void selectPath(String pathId, String source, String skillLevel, ResultCallback<DashboardState> callback) {
        if (BuildConfig.OFFLINE_DEMO_MODE) {
            main.post(() -> callback.onResult(fallback.currentDashboard(), new IllegalStateException("offline demo mode")));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject()
                    .put("clientRequestId", UUID.randomUUID().toString())
                    .put("pathId", pathId)
                    .put("selectionSource", source)
                    .put("skillLevel", skillLevel == null ? JSONObject.NULL : skillLevel);
                requestJson("POST", "/api/learners/me/path-selection", body);
                List<LearningTrack> tracks = getLearningPaths();
                DashboardState state = mapDashboard(requestJson("GET", "/api/learners/me/dashboard", null), tracks);
                main.post(() -> callback.onResult(state, null));
            } catch (Exception e) {
                main.post(() -> callback.onResult(fallback.currentDashboard(), e));
            }
        });
    }

    public void fetchMissionDetail(String missionId, ResultCallback<Mission> callback) {
        if (BuildConfig.OFFLINE_DEMO_MODE) {
            main.post(() -> callback.onResult(fallback.currentDashboard().nextMission, new IllegalStateException("offline demo mode")));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject detail = requestJson("GET", "/api/learners/me/missions/" + missionId, null);
                main.post(() -> callback.onResult(mapMission(detail), null));
            } catch (Exception e) {
                main.post(() -> callback.onResult(fallback.currentDashboard().nextMission, e));
            }
        });
    }

    public void startMission(String missionId, ResultCallback<Mission> callback) {
        if (BuildConfig.OFFLINE_DEMO_MODE) {
            main.post(() -> callback.onResult(fallback.currentDashboard().nextMission, new IllegalStateException("offline demo mode")));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject().put("clientRequestId", UUID.randomUUID().toString()).put("source", "android_app");
                JSONObject response = requestJson("POST", "/api/learners/me/missions/" + missionId + "/start", body);
                Mission mission = mapMission(response.getJSONObject("mission"));
                main.post(() -> callback.onResult(mission, null));
            } catch (Exception e) {
                main.post(() -> callback.onResult(fallback.currentDashboard().nextMission, e));
            }
        });
    }

    public void completeMission(String missionId, int timeSpentSeconds, ResultCallback<DashboardState> callback) {
        if (BuildConfig.OFFLINE_DEMO_MODE) {
            main.post(() -> callback.onResult(fallback.completedDashboard(), new IllegalStateException("offline demo mode")));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject verificationPayload = new JSONObject().put("manualConfirmation", true);
                JSONObject body = new JSONObject()
                    .put("clientRequestId", UUID.randomUUID().toString())
                    .put("verificationMethod", "manual_dev_seed")
                    .put("verificationPayload", verificationPayload)
                    .put("timeSpentSeconds", timeSpentSeconds);
                requestJson("POST", "/api/learners/me/missions/" + missionId + "/complete", body);
                List<LearningTrack> tracks = getLearningPaths();
                DashboardState state = mapDashboard(requestJson("GET", "/api/learners/me/dashboard", null), tracks);
                main.post(() -> callback.onResult(state, null));
            } catch (Exception e) {
                main.post(() -> callback.onResult(fallback.currentDashboard(), e));
            }
        });
    }

    private List<LearningTrack> getLearningPaths() throws Exception {
        JSONObject response = requestJson("GET", "/api/learning-paths", null);
        JSONArray paths = response.optJSONArray("paths");
        List<LearningTrack> tracks = new ArrayList<>();
        if (paths == null) return tracks;
        for (int i = 0; i < paths.length(); i++) {
            JSONObject p = paths.getJSONObject(i);
            tracks.add(new LearningTrack(
                p.optString("pathId"),
                p.optString("title"),
                p.optString("subtitle"),
                p.optString("difficulty")
            ));
        }
        return tracks;
    }

    private DashboardState mapDashboard(JSONObject response, List<LearningTrack> tracks) throws Exception {
        JSONObject learner = response.getJSONObject("learner");
        JSONObject rank = learner.getJSONObject("rank");
        JSONObject streak = learner.getJSONObject("streak");
        JSONObject activePath = learner.optJSONObject("activePath");
        JSONArray missions = response.optJSONArray("activeMissions");
        Mission nextMission = missions != null && missions.length() > 0 ? mapMission(missions.getJSONObject(0)) : fallback.currentDashboard().nextMission;
        if (tracks.isEmpty()) tracks = fallback.currentDashboard().tracks;
        return new DashboardState(
            learner.optString("displayName", "Hunter"),
            activePath == null ? "Choose a learning path" : activePath.optString("title", "Active learning path"),
            rank.optString("label", "Rank E"),
            learner.optInt("currentXp", 0) + " / " + learner.optInt("xpToNextLevel", 0) + " XP",
            streak.optInt("currentDays", 0) + "-day streak" + (streak.optBoolean("graceAvailable") ? " · grace ready" : ""),
            rank.optInt("progressPercent", 0),
            tracks,
            roadmapFromTracks(rank),
            nextMission
        );
    }

    private List<RankNode> roadmapFromTracks(JSONObject currentRank) {
        List<RankNode> nodes = new ArrayList<>();
        String currentRankId = currentRank.optString("rankId");
        for (RankNode demo : fallback.currentDashboard().roadmap) {
            RankNode.State state = demo.rankId.equals(currentRankId) ? RankNode.State.CURRENT : demo.state;
            nodes.add(new RankNode(demo.rankId, demo.label, demo.goal, demo.reward, state));
        }
        return nodes;
    }

    private Mission mapMission(JSONObject m) {
        List<String> checklist = new ArrayList<>();
        JSONArray instructions = m.optJSONArray("instructions");
        if (instructions != null) {
            for (int i = 0; i < instructions.length(); i++) checklist.add(instructions.optString(i));
        }
        if (checklist.isEmpty()) checklist.add(m.optString("summary", "Follow the mission instructions."));
        return new Mission(
            m.optString("missionId"),
            m.optString("title"),
            m.optString("objective", m.optString("summary")),
            rewardLabel(m.optJSONArray("rewardPreview")),
            m.optString("status"),
            m.optString("requirement"),
            m.optInt("estimatedMinutes", 15),
            checklist
        );
    }

    private String rewardLabel(JSONArray rewards) {
        if (rewards == null || rewards.length() == 0) return "Backend reward pending";
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < rewards.length(); i++) {
            JSONObject reward = rewards.optJSONObject(i);
            if (reward != null) labels.add(reward.optString("label"));
        }
        return join(labels, " · ");
    }

    private JSONObject requestJson(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(800);
        conn.setReadTimeout(1200);
        conn.setRequestProperty("Accept", "application/json");
        if (body != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            try (OutputStream out = conn.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        }
        int code = conn.getResponseCode();
        BufferedReader reader = new BufferedReader(new InputStreamReader(code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        if (code >= 400) throw new IllegalStateException("API " + code + ": " + sb);
        return new JSONObject(sb.toString());
    }

    private static String stripTrailingSlash(String value) {
        return value != null && value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String join(List<String> values, String separator) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (value == null || value.isEmpty()) continue;
            if (out.length() > 0) out.append(separator);
            out.append(value);
        }
        return out.length() == 0 ? "Backend reward pending" : out.toString();
    }
}
