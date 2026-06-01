package com.goai.chessboard.service;

import com.goai.chessboard.dto.TutorialProgressView;
import com.goai.chessboard.dto.TutorialTaskView;
import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TutorialService {
    private final Set<Integer> startedTaskIds = ConcurrentHashMap.newKeySet();
    private final Set<Integer> completedTaskIds = ConcurrentHashMap.newKeySet();

    public TutorialProgressView getProgress() {
        List<TutorialTaskView> tasks = baseTasks();
        List<TutorialTaskView> merged = new ArrayList<>(tasks.size());
        int completed = 0;
        for (TutorialTaskView t : tasks) {
            boolean started = startedTaskIds.contains(t.id());
            boolean done = completedTaskIds.contains(t.id());
            if (done) completed++;
            merged.add(new TutorialTaskView(t.id(), t.title(), t.goal(), t.ruleTip(), started, done));
        }
        return new TutorialProgressView(completed, merged.size(), merged);
    }

    public TutorialProgressView startTask(int taskId) {
        assertTaskExists(taskId);
        if (!completedTaskIds.contains(taskId)) {
            startedTaskIds.add(taskId);
        }
        return getProgress();
    }

    public void onPlayerMove(GameState game, int playerRow, int playerCol, int capturedByPlayer, boolean koCreated) {
        // 任务1：落1手
        if (startedTaskIds.contains(1) && !completedTaskIds.contains(1)) {
            completedTaskIds.add(1);
        }
        // 任务2：提子
        if (startedTaskIds.contains(2) && !completedTaskIds.contains(2) && capturedByPlayer > 0) {
            completedTaskIds.add(2);
        }
        // 任务3：理解打劫（出现劫点即判定通过）
        if (startedTaskIds.contains(3) && !completedTaskIds.contains(3) && koCreated) {
            completedTaskIds.add(3);
        }
        // 任务4：占角+拆边（角部落子后，在边上再落一手）
        if (startedTaskIds.contains(4) && !completedTaskIds.contains(4) && hasCornerAndEdgeStone(game)) {
            completedTaskIds.add(4);
        }
    }

    private boolean hasCornerAndEdgeStone(GameState game) {
        int size = game.getBoardSize();
        boolean corner = false;
        boolean edge = false;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (game.getBoard()[r][c] != StoneColor.BLACK) continue;
                if (isCorner(r, c, size)) corner = true;
                if (isEdgeNotCorner(r, c, size)) edge = true;
            }
        }
        return corner && edge;
    }

    private boolean isCorner(int row, int col, int size) {
        int band = 3;
        boolean top = row < band;
        boolean bottom = row >= size - band;
        boolean left = col < band;
        boolean right = col >= size - band;
        return (top || bottom) && (left || right);
    }

    private boolean isEdgeNotCorner(int row, int col, int size) {
        boolean edge = row == 0 || col == 0 || row == size - 1 || col == size - 1;
        return edge && !isCorner(row, col, size);
    }

    private void assertTaskExists(int taskId) {
        boolean exists = baseTasks().stream().anyMatch(t -> t.id() == taskId);
        if (!exists) throw new IllegalArgumentException("新手任务不存在");
    }

    private List<TutorialTaskView> baseTasks() {
        return List.of(
                new TutorialTaskView(1, "任务1：认识棋盘", "点击开始后，在19路棋盘任意落1手", "围棋落子后不能移动，先熟悉星位与角部价值。", false, false),
                new TutorialTaskView(2, "任务2：学会提子", "点击开始后，在对局中完成1次提子", "对方棋块无气时会被提走，这是围棋攻防基础。", false, false),
                new TutorialTaskView(3, "任务3：理解打劫", "点击开始后，制造或进入一次劫争局面", "同形循环禁止立即重现，需先在别处寻求劫材。", false, false),
                new TutorialTaskView(4, "任务4：布局方向", "点击开始后，完成占角并在边上落子", "布局先占角，再向边和中腹发展，效率更高。", false, false)
        );
    }
}
