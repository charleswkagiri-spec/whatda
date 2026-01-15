package com.ligitabl.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ligitabl.application.usecase.GetMyPredictionUseCase;
import com.ligitabl.application.usecase.SwapTeamsUseCase;
import com.ligitabl.application.usecase.UpdatePredictionOrderUseCase;
import com.ligitabl.domain.error.DomainError;
import com.ligitabl.domain.model.aggregate.UserPrediction;
import com.ligitabl.domain.model.entity.PredictionEntry;
import com.ligitabl.domain.model.valueobject.Round;
import com.ligitabl.domain.model.valueobject.TeamCode;
import com.ligitabl.domain.model.valueobject.UserId;
import com.ligitabl.domain.repository.PredictionRepository;
import io.vavr.control.Either;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * Controller using clean architecture with use cases and Either monad.
 * Railway-oriented programming for error handling.
 */
@Controller
@RequiredArgsConstructor
public class PlayerController {

    private final GetMyPredictionUseCase getMyPredictionUseCase;
    private final SwapTeamsUseCase swapTeamsUseCase;
    private final UpdatePredictionOrderUseCase updatePredictionOrderUseCase;
    private final PredictionRepository predictionRepository;
    private final ObjectMapper objectMapper;
    
    // Stub: In real app, get from security context
    private static final UserId CURRENT_USER_ID = UserId.ofUnsafe("current-user-id");

    @GetMapping("/predictions/demo-reset")
    public String resetDemo(RedirectAttributes redirectAttributes) {
        predictionRepository.resetDemo();
        redirectAttributes.addFlashAttribute("message", "Demo reset! Start from initial prediction again.");
        redirectAttributes.addFlashAttribute("messageType", "success");
        return "redirect:/predictions/me";
    }

    @GetMapping("/predictions/me")
    public String myPredictions(
            @RequestParam(required = false, defaultValue = "19") Integer roundParam,
            @RequestParam(required = false, defaultValue = "open") String state,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            Model model) {

        // Parse round - using Either for validation
        Either<DomainError, Round> roundResult = Round.of(roundParam);
        
        if (roundResult.isLeft()) {
            model.addAttribute("error", roundResult.getLeft().getMessage());
            return "error";
        }
        
        Round round = roundResult.get();
        Round currentRound = Round.ofUnsafe(19); // Stub
        boolean isCurrentRound = round.equals(currentRound);

        model.addAttribute("pageTitle", "My Predictions");
        model.addAttribute("currentRound", currentRound.getValue());
        model.addAttribute("viewingRound", round.getValue());
        model.addAttribute("isCurrentRound", isCurrentRound);
        model.addAttribute("roundState", state);

        boolean isOpen = "open".equals(state);

        if (isCurrentRound && isOpen) {
            // Get prediction using use case - Railway-oriented
            Either<DomainError, UserPrediction> predictionResult = 
                getMyPredictionUseCase.execute(CURRENT_USER_ID, round);
            
            // Handle Either result
            return predictionResult.fold(
                error -> handleError(error, model),
                prediction -> renderCurrentRoundView(prediction, model, hxRequest)
            );
        } else {
            return renderHistoricalView(round, model, hxRequest);
        }
    }

    /**
     * Swap two teams - uses Either monad for error handling.
     */
    @PostMapping("/predictions/swap")
    public String makeSwap(
            @RequestParam String teamA,
            @RequestParam String teamB,
            Model model) {

        Round round = Round.ofUnsafe(19);
        
        // Parse team codes using Either
        Either<DomainError, TeamCode> teamAResult = TeamCode.of(teamA);
        Either<DomainError, TeamCode> teamBResult = TeamCode.of(teamB);
        
        // Combine results using flatMap (railway-oriented)
        Either<DomainError, UserPrediction> result = teamAResult
            .flatMap(codeA -> teamBResult
                .flatMap(codeB -> {
                    SwapTeamsUseCase.Command command = 
                        new SwapTeamsUseCase.Command(CURRENT_USER_ID, round, codeA, codeB);
                    return swapTeamsUseCase.execute(command);
                }));
        
        // Handle result
        return result.fold(
            error -> {
                model.addAttribute("error", error.getMessage());
                return "fragments/prediction-table";
            },
            prediction -> {
                model.addAttribute("predictions", toPredictionRows(prediction));
                return "fragments/prediction-table";
            }
        );
    }

    /**
     * Update entire prediction order - Railway-oriented.
     */
    @PostMapping("/predictions/swap-multiple")
    @ResponseBody
    public ResponseEntity<?> makeMultipleSwaps(@RequestBody Map<String, List<String>> request) {
        List<String> teamCodeStrings = request.get("teamCodes");
        Round round = Round.ofUnsafe(19);
        
        // Parse all team codes - collect Either results
        List<Either<DomainError, TeamCode>> teamCodeResults = teamCodeStrings.stream()
            .map(TeamCode::of)
            .toList();
        
        // Check if all are valid
        if (teamCodeResults.stream().anyMatch(Either::isLeft)) {
            DomainError error = teamCodeResults.stream()
                .filter(Either::isLeft)
                .map(Either::getLeft)
                .findFirst()
                .get();
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "error", error.getMessage()));
        }
        
        // Extract valid codes
        List<TeamCode> teamCodes = teamCodeResults.stream()
            .map(Either::get)
            .toList();
        
        // Execute use case
        UpdatePredictionOrderUseCase.Command command = 
            new UpdatePredictionOrderUseCase.Command(CURRENT_USER_ID, round, teamCodes);
        
        Either<DomainError, UserPrediction> result = updatePredictionOrderUseCase.execute(command);
        
        // Return response based on Either result
        return result.fold(
            error -> ResponseEntity.badRequest()
                .body(Map.of("success", false, "error", error.getMessage())),
            prediction -> ResponseEntity.ok()
                .body(Map.of("success", true, "message", "Prediction updated successfully"))
        );
    }

    // Helper methods
    
    private String handleError(DomainError error, Model model) {
        model.addAttribute("error", error.getMessage());
        model.addAttribute("errorCode", error.getCode());
        return "error";
    }
    
    private String renderCurrentRoundView(UserPrediction prediction, Model model, String hxRequest) {
        model.addAttribute("predictions", toPredictionRows(prediction));
        model.addAttribute("canSwap", prediction.canSwapNow());
        model.addAttribute("isInitialPrediction", prediction.isInitialPrediction());
        
        try {
            model.addAttribute("predictionsJson", objectMapper.writeValueAsString(
                toPredictionRows(prediction)));
            model.addAttribute("currentStandingsJson", "{}");
            model.addAttribute("currentPointsJson", "{}");
            model.addAttribute("fixturesJson", "{}");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize predictions", e);
        }
        
        if (hxRequest != null && !hxRequest.isBlank()) {
            return "predictions/me :: predictionPage";
        }
        
        return "predictions/me";
    }
    
    private String renderHistoricalView(Round round, Model model, String hxRequest) {
        // Stub for historical view
        model.addAttribute("predictions", List.of());
        model.addAttribute("roundScore", null);
        
        if (hxRequest != null && !hxRequest.isBlank()) {
            return "predictions/me :: predictionPage";
        }
        
        return "predictions/me";
    }
    
    /**
     * Converts domain entities to DTOs for view.
     */
    private List<PredictionRow> toPredictionRows(UserPrediction prediction) {
        return prediction.getEntries().stream()
            .map(entry -> new PredictionRow(
                entry.getPosition().getValue(),
                entry.getTeamCode().getValue(),
                entry.getTeamName(),
                entry.getCrestUrl(),
                null,
                null
            ))
            .toList();
    }
    
    // DTO for view
    private record PredictionRow(
        Integer position,
        String teamCode,
        String teamName,
        String crestUrl,
        Integer hit,
        Integer actualPosition
    ) {}
}
