package github.erlurdor.service.bonus;

import github.erlurdor.entity.bonus.OperationState;
import github.erlurdor.entity.bonus.OperationStateEnum;
import github.erlurdor.entity.bonus.OperationType;
import github.erlurdor.entity.bonus.OperationTypeEnum;
import github.erlurdor.repository.bonus.OperationStateRepository;
import github.erlurdor.repository.bonus.OperationTypeRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис для получения справочных данных (типы и состояния операций).
 * <p>
 * Вынесен в отдельный бин, чтобы Spring AOP мог перехватывать вызовы методов
 * и применять кеширование через @Cacheable. Вызов приватных методов внутри
 * того же класса (self-invocation) обходит прокси и делает @Cacheable неработающим.
 * <p>
 * Использует findById() вместо getReferenceById() для полной загрузки entity
 * до помещения в кеш — Hibernate-прокси из getReferenceById() при попытке обращения
 * к полям вне сессии вызовет LazyInitializationException.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ReferenceDataService {

    OperationTypeRepository operationTypeRepository;
    OperationStateRepository operationStateRepository;

    @Cacheable("operationTypes")
    @Transactional(readOnly = true)
    public OperationType getOperationType(OperationTypeEnum type) {
        return operationTypeRepository.findById(type.id())
                .orElseThrow(() -> new IllegalStateException("OperationType not found: " + type));
    }

    @Cacheable("operationStates")
    @Transactional(readOnly = true)
    public OperationState getOperationState(OperationStateEnum state) {
        return operationStateRepository.findById(state.id())
                .orElseThrow(() -> new IllegalStateException("OperationState not found: " + state));
    }
}
