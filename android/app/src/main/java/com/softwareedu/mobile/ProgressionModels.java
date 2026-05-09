package com.softwareedu.mobile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Mirrors backend-owned progression DTOs. The app displays these values; it must not derive XP/rank truth locally. */
public final class ProgressionModels {
    public static final class LearningTrack {
        public final String pathId, title, subtitle, difficulty;
        public LearningTrack(String pathId, String title, String subtitle, String difficulty) {
            this.pathId = pathId; this.title = title; this.subtitle = subtitle; this.difficulty = difficulty;
        }
    }

    public static final class RankNode {
        public enum State { LOCKED, CURRENT, COMPLETED, GATED }
        public final String rankId, label, goal, reward;
        public final State state;
        public RankNode(String rankId, String label, String goal, String reward, State state) {
            this.rankId = rankId; this.label = label; this.goal = goal; this.reward = reward; this.state = state;
        }
    }

    public static final class Mission {
        public final String missionId, title, objective, reward, status, requirement;
        public final int estimatedMinutes;
        public final List<String> checklist;
        public Mission(String missionId, String title, String objective, String reward, String status, String requirement, int estimatedMinutes, List<String> checklist) {
            this.missionId = missionId; this.title = title; this.objective = objective; this.reward = reward; this.status = status; this.requirement = requirement; this.estimatedMinutes = estimatedMinutes; this.checklist = checklist;
        }
    }

    public static final class DashboardState {
        public final String learnerName, activePathTitle, rankLabel, xpLabel, streakLabel;
        public final int rankProgressPercent;
        public final List<LearningTrack> tracks;
        public final List<RankNode> roadmap;
        public final Mission nextMission;
        public DashboardState(String learnerName, String activePathTitle, String rankLabel, String xpLabel, String streakLabel, int rankProgressPercent, List<LearningTrack> tracks, List<RankNode> roadmap, Mission nextMission) {
            this.learnerName = learnerName; this.activePathTitle = activePathTitle; this.rankLabel = rankLabel; this.xpLabel = xpLabel; this.streakLabel = streakLabel; this.rankProgressPercent = rankProgressPercent; this.tracks = tracks; this.roadmap = roadmap; this.nextMission = nextMission;
        }
    }

    public interface ProgressionRepository { DashboardState currentDashboard(); }

    /** Demo preview adapter until the backend exposes expanded rank E→S roadmap/config endpoints. */
    public static final class DemoProgressionRepository implements ProgressionRepository {
        @Override public DashboardState currentDashboard() { return dashboard(false); }

        public DashboardState completedDashboard() { return dashboard(true); }

        private DashboardState dashboard(boolean completed) {
            List<LearningTrack> tracks = Arrays.asList(
                new LearningTrack("fullstack-dotnet-angular", "C#/.NET + Angular", "Build APIs and ship a full-stack UI.", "Beginner"),
                new LearningTrack("angular-typescript", "Angular + TypeScript", "Component skills, routing, forms, state.", "Beginner"),
                new LearningTrack("sql-data", "SQL + Data", "Queries, schemas, and reporting foundations.", "Beginner")
            );
            List<RankNode> ranks = new ArrayList<>();
            ranks.add(new RankNode("rank-e-onboarding", "1", completed ? "Stack map cleared" : "Stack map", completed ? "+40 XP earned" : "+40 XP · next", completed ? RankNode.State.COMPLETED : RankNode.State.CURRENT));
            ranks.add(new RankNode("rank-e-csharp", "2", "C# variables", "+25 XP", completed ? RankNode.State.CURRENT : RankNode.State.LOCKED));
            ranks.add(new RankNode("rank-e-api", "3", "Health API", "+35 XP", RankNode.State.LOCKED));
            ranks.add(new RankNode("rank-d-foundations", "Rank D", "C# syntax · Angular components", "Challenge gate", RankNode.State.LOCKED));
            ranks.add(new RankNode("rank-c-builder", "Rank C", "CRUD APIs · forms · validation", "Project module", RankNode.State.LOCKED));
            ranks.add(new RankNode("rank-b-integrator", "Rank B", "Auth · state · test basics", "Skill unlocks", RankNode.State.LOCKED));
            ranks.add(new RankNode("rank-a-shipper", "Rank A", "Deployable capstone", "Portfolio reward", RankNode.State.GATED));
            ranks.add(new RankNode("rank-s-architect", "Rank S", "System design mastery", "Master challenge", RankNode.State.LOCKED));
            Mission mission = new Mission(
                completed ? "mission-csharp-variables" : "mission-meet-your-stack",
                completed ? "Lesson 2: C# Variables" : "Lesson 1: Meet Your Stack",
                completed ? "Learn how C# stores data before connecting it to API responses." : "Understand how C#, .NET API, and Angular fit together.",
                completed ? "+25 XP · C# Basics" : "+40 XP · .NET API Basics unlocked",
                completed ? "assigned" : "assigned",
                "manual_dev_seed — demo only",
                completed ? 10 : 8,
                completed
                    ? Arrays.asList("Read the variable example", "Choose the matching data type", "Confirm the knowledge check")
                    : Arrays.asList("View the stack map", "Identify backend vs frontend", "Confirm the demo verification seed")
            );
            return new DashboardState("Hunter", "C#/.NET + Angular Full-Stack Path", "Rank E — Novice Developer", completed ? "40 / 100 XP" : "0 / 100 XP", completed ? "1-day streak · active" : "0-day streak · grace ready", completed ? 40 : 0, tracks, ranks, mission);
        }
    }
}
