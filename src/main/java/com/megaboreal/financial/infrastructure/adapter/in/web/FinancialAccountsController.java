package com.megaboreal.financial.infrastructure.adapter.in.web;

import com.megaboreal.financial.domain.model.CreateFinancialAccountCommand;
import com.megaboreal.financial.domain.model.UpdateFinancialAccountCommand;
import com.megaboreal.financial.domain.port.in.CreateFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.DeleteFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.GetFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.ListFinancialAccountsUseCase;
import com.megaboreal.financial.domain.port.in.UpdateFinancialAccountUseCase;
import com.megaboreal.financial.infrastructure.adapter.in.web.dto.CreateFinancialAccountRequest;
import com.megaboreal.financial.infrastructure.adapter.in.web.dto.FinancialAccountResponse;
import com.megaboreal.financial.infrastructure.adapter.in.web.dto.UpdateFinancialAccountRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations/{organizationId}/accounts")
public class FinancialAccountsController {

	private final ListFinancialAccountsUseCase listFinancialAccountsUseCase;
	private final CreateFinancialAccountUseCase createFinancialAccountUseCase;
	private final GetFinancialAccountUseCase getFinancialAccountUseCase;
	private final UpdateFinancialAccountUseCase updateFinancialAccountUseCase;
	private final DeleteFinancialAccountUseCase deleteFinancialAccountUseCase;

	public FinancialAccountsController(ListFinancialAccountsUseCase listFinancialAccountsUseCase,
			CreateFinancialAccountUseCase createFinancialAccountUseCase,
			GetFinancialAccountUseCase getFinancialAccountUseCase,
			UpdateFinancialAccountUseCase updateFinancialAccountUseCase,
			DeleteFinancialAccountUseCase deleteFinancialAccountUseCase) {
		this.listFinancialAccountsUseCase = listFinancialAccountsUseCase;
		this.createFinancialAccountUseCase = createFinancialAccountUseCase;
		this.getFinancialAccountUseCase = getFinancialAccountUseCase;
		this.updateFinancialAccountUseCase = updateFinancialAccountUseCase;
		this.deleteFinancialAccountUseCase = deleteFinancialAccountUseCase;
	}

	@GetMapping
	@PreAuthorize("@authorizationService.hasPermission('accounts:read', #organizationId)")
	public List<FinancialAccountResponse> list(@PathVariable UUID organizationId,
			@RequestParam(required = false) UUID branchId) {
		return listFinancialAccountsUseCase.list(organizationId, branchId).stream()
				.map(FinancialAccountResponse::of)
				.toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@authorizationService.hasPermission('accounts:write', #organizationId)")
	public FinancialAccountResponse create(@PathVariable UUID organizationId,
			@Valid @RequestBody CreateFinancialAccountRequest request) {
		return FinancialAccountResponse.of(createFinancialAccountUseCase.create(organizationId,
				new CreateFinancialAccountCommand(request.branchId(), request.name(), request.type(),
						request.bankCode(), request.agency(), request.accountNumber(), request.currency(),
						request.initialBalance())));
	}

	@GetMapping("/{accountId}")
	@PreAuthorize("@authorizationService.hasPermission('accounts:read', #organizationId)")
	public FinancialAccountResponse get(@PathVariable UUID organizationId, @PathVariable UUID accountId) {
		return FinancialAccountResponse.of(getFinancialAccountUseCase.get(organizationId, accountId));
	}

	@PatchMapping("/{accountId}")
	@PreAuthorize("@authorizationService.hasPermission('accounts:write', #organizationId)")
	public FinancialAccountResponse update(@PathVariable UUID organizationId, @PathVariable UUID accountId,
			@Valid @RequestBody UpdateFinancialAccountRequest request) {
		return FinancialAccountResponse.of(updateFinancialAccountUseCase.update(organizationId, accountId,
				new UpdateFinancialAccountCommand(request.branchId(), request.name(), request.type(),
						request.bankCode(), request.agency(), request.accountNumber(), request.currency(),
						request.initialBalance(), request.status())));
	}

	@DeleteMapping("/{accountId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@authorizationService.hasPermission('accounts:delete', #organizationId)")
	public void delete(@PathVariable UUID organizationId, @PathVariable UUID accountId) {
		deleteFinancialAccountUseCase.delete(organizationId, accountId);
	}
}
