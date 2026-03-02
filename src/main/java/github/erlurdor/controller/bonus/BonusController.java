package github.erlurdor.controller.bonus;

import github.erlurdor.dto.bonus.request.BonusOperationRequest;
import github.erlurdor.dto.bonus.response.BalanceResponse;
import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.dto.bonus.response.ErrorResponse;
import github.erlurdor.dto.bonus.response.OperationHistoryPageResponse;
import github.erlurdor.service.bonus.BonusService;
import github.erlurdor.system.Constant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 21:58
 */
@RestController
@RequestMapping(Constant.Url.Bonus.BONUS)
@Tag(name = "Bonus Operations", description = "API для управления бонусами по картам клиентов")

@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BonusController {
    BonusService bonusService;

    @Operation(summary = "Создать операцию", description = "Начисление или списание бонусов по карте клиента")
    @ApiResponse(responseCode = "201", description = "Операция успешно создана")
    @ApiResponse(responseCode = "400", description = "Ошибка валидации или недостаточный баланс",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/operations")
    public ResponseEntity<BonusOperationResponse> createOperation(@Valid @RequestBody BonusOperationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bonusService.createOperation(request));
    }

    @Operation(summary = "Возврат операции", description = "Возврат ранее выполненной операции (начисления или списания)")
    @ApiResponse(responseCode = "201", description = "Возврат успешно выполнен")
    @ApiResponse(responseCode = "400", description = "Операция уже возвращена или не поддерживает возврат",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Операция не найдена",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/operations/{operationId}/reversal")
    public ResponseEntity<BonusOperationResponse> reversal(@PathVariable long operationId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bonusService.reverseOperation(operationId));
    }

    @Operation(summary = "Получить баланс", description = "Текущий баланс бонусов по номеру карты")
    @ApiResponse(responseCode = "200", description = "Баланс карты")
    @ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{cardNumber}/balance")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String cardNumber) {
        return ResponseEntity.ok(bonusService.getBalance(cardNumber));
    }

    @Operation(summary = "История операций", description = "Постраничная история операций по номеру карты")
    @ApiResponse(responseCode = "200", description = "Страница истории операций")
    @ApiResponse(responseCode = "404", description = "Карта не найдена",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{cardNumber}/history")
    public ResponseEntity<OperationHistoryPageResponse> getHistory(
            @PathVariable String cardNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(bonusService.getHistory(cardNumber, page, size));
    }
}
