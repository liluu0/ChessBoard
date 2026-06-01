package com.goai.chessboard.controller;

import com.goai.chessboard.common.ApiResponse;
import com.goai.chessboard.dto.CreateGameRequest;
import com.goai.chessboard.dto.EngineModeRequest;
import com.goai.chessboard.dto.EngineModeView;
import com.goai.chessboard.dto.GameActionRequest;
import com.goai.chessboard.dto.GameView;
import com.goai.chessboard.dto.HistoryItem;
import com.goai.chessboard.dto.MoveRequest;
import com.goai.chessboard.dto.TutorialProgressView;
import com.goai.chessboard.dto.StartTutorialTaskRequest;
import com.goai.chessboard.service.GameService;
import com.goai.chessboard.service.AiEngineRouter;
import com.goai.chessboard.service.TutorialService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/games")
@CrossOrigin(origins = "*")
public class GameController {
    private final GameService gameService;
    private final TutorialService tutorialService;
    private final AiEngineRouter aiEngineRouter;

    public GameController(GameService gameService, TutorialService tutorialService, AiEngineRouter aiEngineRouter) {
        this.gameService = gameService;
        this.tutorialService = tutorialService;
        this.aiEngineRouter = aiEngineRouter;
    }

    @PostMapping
    public ApiResponse<GameView> createGame(@Valid @RequestBody CreateGameRequest request) {
        return ApiResponse.ok(gameService.createGame(request.boardSize()));
    }

    @GetMapping("/{gameId}")
    public ApiResponse<GameView> getGame(@PathVariable String gameId) {
        return ApiResponse.ok(gameService.getGame(gameId));
    }

    @PostMapping("/move")
    public ApiResponse<GameView> move(@Valid @RequestBody MoveRequest request) {
        return ApiResponse.ok(gameService.playerMove(request.gameId(), request.row(), request.col()));
    }

    @PostMapping("/undo")
    public ApiResponse<GameView> undo(@Valid @RequestBody GameActionRequest request) {
        return ApiResponse.ok(gameService.undo(request.gameId()));
    }

    @PostMapping("/pause")
    public ApiResponse<GameView> pause(@Valid @RequestBody GameActionRequest request) {
        return ApiResponse.ok(gameService.pause(request.gameId()));
    }

    @PostMapping("/resume")
    public ApiResponse<GameView> resume(@Valid @RequestBody GameActionRequest request) {
        return ApiResponse.ok(gameService.resume(request.gameId()));
    }

    @PostMapping("/commentary/refresh")
    public ApiResponse<GameView> refreshCommentary(@Valid @RequestBody GameActionRequest request) {
        return ApiResponse.ok(gameService.refreshCommentary(request.gameId()));
    }

    @GetMapping("/history")
    public ApiResponse<List<HistoryItem>> history() {
        return ApiResponse.ok(gameService.listHistory());
    }

    @GetMapping("/tutorial/tasks")
    public ApiResponse<TutorialProgressView> tutorialTasks() {
        return ApiResponse.ok(tutorialService.getProgress());
    }

    @PostMapping("/tutorial/start")
    public ApiResponse<TutorialProgressView> startTutorialTask(@Valid @RequestBody StartTutorialTaskRequest request) {
        return ApiResponse.ok(tutorialService.startTask(request.taskId()));
    }

    @GetMapping("/engine-mode")
    public ApiResponse<EngineModeView> getEngineMode() {
        return ApiResponse.ok(new EngineModeView(aiEngineRouter.getPreferredMode(), List.of("heuristic", "katago")));
    }

    @PostMapping("/engine-mode")
    public ApiResponse<EngineModeView> setEngineMode(@Valid @RequestBody EngineModeRequest request) {
        aiEngineRouter.setPreferredMode(request.mode());
        return ApiResponse.ok(new EngineModeView(aiEngineRouter.getPreferredMode(), List.of("heuristic", "katago")));
    }
}
