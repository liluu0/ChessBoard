<script setup>
import { computed, onMounted, ref } from "vue";
import GoBoard from "./components/GoBoard.vue";
import {
  createGame,
  move,
  pause,
  refreshCommentary,
  resume,
  undo,
  fetchTutorialTasks,
  startTutorialTask,
  getEngineMode,
  setEngineMode
} from "./api/gameApi";

const game = ref(null);
const tutorial = ref({ completedCount: 0, totalCount: 0, tasks: [] });
const loading = ref(false);
const aiThinking = ref(false);
const error = ref("");
const activeTab = ref("play");
const theme = ref("night");
const engineMode = ref("heuristic");

const tutorialPercent = computed(() => {
  if (!tutorial.value.totalCount) return 0;
  return Math.round((tutorial.value.completedCount / tutorial.value.totalCount) * 100);
});

async function initGame() {
  loading.value = true;
  error.value = "";
  try {
    game.value = await createGame();
  } catch (e) {
    error.value = e.message;
  } finally {
    loading.value = false;
  }
}

async function loadTutorial() {
  try {
    tutorial.value = await fetchTutorialTasks();
  } catch (e) {
    error.value = e.message;
  }
}

async function loadEngineMode() {
  try {
    const data = await getEngineMode();
    engineMode.value = data.currentMode || "heuristic";
  } catch (e) {
    error.value = e.message;
  }
}

async function changeEngineMode(mode) {
  try {
    const data = await setEngineMode(mode);
    engineMode.value = data.currentMode;
    if (game.value) game.value.aiEngineUsed = data.currentMode;
  } catch (e) {
    error.value = e.message;
  }
}

async function startTask(taskId) {
  try {
    tutorial.value = await startTutorialTask(taskId);
  } catch (e) {
    error.value = e.message;
  }
}

async function placeStone({ row, col }) {
  if (!game.value || aiThinking.value || game.value.paused) return;
  if (game.value.board?.[row]?.[col] !== null) return;

  const prevCell = game.value.board[row][col];
  const prevEval = game.value.aiMoveEvaluation;
  const prevCommentary = game.value.aiCommentary;
  game.value.board[row][col] = "BLACK";
  game.value.aiMoveEvaluation = "AI正在思考上一手应对...";
  game.value.aiCommentary = "已记录你的落子，正在根据对手下一手刷新指导。";

  aiThinking.value = true;
  error.value = "";
  try {
    game.value = await move(game.value.gameId, row, col);
    loadTutorial();
  } catch (e) {
    game.value.board[row][col] = prevCell;
    game.value.aiMoveEvaluation = prevEval;
    game.value.aiCommentary = prevCommentary;
    error.value = e.message;
  } finally {
    aiThinking.value = false;
  }
}

async function doUndo() {
  if (!game.value || aiThinking.value) return;
  game.value = await undo(game.value.gameId);
}

async function doPause() {
  if (!game.value || aiThinking.value) return;
  game.value = await pause(game.value.gameId);
}

async function doResume() {
  if (!game.value || aiThinking.value) return;
  game.value = await resume(game.value.gameId);
}

async function doRefreshCommentary() {
  if (!game.value || aiThinking.value) return;
  game.value = await refreshCommentary(game.value.gameId);
}

function toggleTheme() {
  theme.value = theme.value === "night" ? "day" : "night";
  document.body.setAttribute("data-theme", theme.value);
  localStorage.setItem("go_theme", theme.value);
}

onMounted(async () => {
  const savedTheme = localStorage.getItem("go_theme");
  if (savedTheme === "day" || savedTheme === "night") theme.value = savedTheme;
  document.body.setAttribute("data-theme", theme.value);
  await initGame();
  await loadTutorial();
  await loadEngineMode();
});
</script>

<template>
  <main class="page">
    <section class="panel tabs">
      <div class="tab-row">
        <button :class="{ active: activeTab === 'play' }" @click="activeTab = 'play'">人机对战</button>
        <button :class="{ active: activeTab === 'coach' }" @click="activeTab = 'coach'">教学专家</button>
        <button :class="{ active: activeTab === 'task' }" @click="activeTab = 'task'">新手任务</button>
      </div>
      <div class="control-row">
        <button class="theme-mini" @click="toggleTheme">{{ theme === "night" ? "白天" : "黑夜" }}</button>
      </div>
    </section>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-if="loading && !game" class="hint">处理中...</p>
    <div class="status-slot">
      <p v-if="aiThinking" class="hint thinking-tip">AI正在思考，请稍候，你暂时不能落子。</p>
    </div>

    <section v-if="activeTab === 'play'" class="panel">
      <header class="title-row">
        <h1>GO-AI TRAINING</h1>
        <span v-if="game" class="turn">手番 {{ game.currentTurn === "BLACK" ? "黑" : "白" }}</span>
      </header>
      <GoBoard
        v-if="game"
        :board="game.board"
        :recommended-row="game.recommendedRow"
        :recommended-col="game.recommendedCol"
        :disabled="aiThinking"
        @place="placeStone"
      />

      <div class="actions">
        <div class="action-row">
          <button :disabled="aiThinking" @click="doUndo">悔棋</button>
          <button :disabled="aiThinking" @click="doPause">暂停</button>
          <button :disabled="aiThinking" @click="doResume">继续</button>
          <button :disabled="aiThinking" @click="doRefreshCommentary">刷新AI讲解</button>
          <button :disabled="aiThinking" @click="initGame">新开一局</button>
        </div>
        <div class="action-row">
          <select class="engine-select" :value="engineMode" @change="changeEngineMode($event.target.value)">
            <option value="heuristic">heuristic（快速）</option>
            <option value="katago">KataGo（棋力高）</option>
          </select>
        </div>
      </div>

      <section class="coach-inline">
        <h2>对局中智能指导</h2>
        <p class="hint">AI引擎：{{ game?.aiEngineUsed || "-" }}</p>
        <p class="coach-text">{{ game?.aiMoveEvaluation || "等待AI落子后给出评价..." }}</p>
        <p class="coach-text">{{ game?.aiCommentary || "正在生成建议..." }}</p>
        <p class="hint">
          推荐落点：
          <span v-if="game?.recommendedRow !== null && game?.recommendedRow !== undefined">
            ({{ game.recommendedRow }}, {{ game.recommendedCol }})
          </span>
          <span v-else>暂无明确推荐</span>
        </p>
      </section>
    </section>

    <section v-if="activeTab === 'coach'" class="panel">
      <h2>AI 围棋教学专家</h2>
      <section class="guide-block">
        <h3>本手教学点评</h3>
        <ul class="guide-list">
          <li>手法评级：{{ game?.playerMoveLabel || "待评估" }}</li>
          <li>问题识别：{{ game?.playerMoveIssue || "暂无" }}</li>
          <li>重下建议：{{ game?.playerMoveSuggestion || "暂无" }}</li>
        </ul>
      </section>
    </section>

    <section v-if="activeTab === 'task'" class="panel">
      <div class="tutorial-head">
        <h2>新手规则任务</h2>
        <span>{{ tutorial.completedCount }}/{{ tutorial.totalCount }}</span>
      </div>
      <div class="progress">
        <div class="progress-inner" :style="{ width: `${tutorialPercent}%` }"></div>
      </div>
      <ul class="task-list">
        <li v-for="task in tutorial.tasks" :key="task.id" class="task">
          <div>
            <p class="task-title">{{ task.title }}</p>
            <p class="task-goal">{{ task.goal }}</p>
            <p class="task-tip">{{ task.ruleTip }}</p>
          </div>
          <button :disabled="task.completed || task.started" @click="startTask(task.id)">
            {{ task.completed ? "已完成" : task.started ? "进行中" : "开始任务" }}
          </button>
        </li>
      </ul>
    </section>
  </main>
</template>
