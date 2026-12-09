package com.megaboreal.financial.application.service;

import com.megaboreal.financial.domain.exception.DomainException;
import com.megaboreal.financial.domain.model.AccountStatus;
import com.megaboreal.financial.domain.model.AuditOperation;
import com.megaboreal.financial.domain.model.AccountType;
import com.megaboreal.financial.domain.model.CreateFinancialAccountCommand;
import com.megaboreal.financial.domain.model.FinancialAccount;
import com.megaboreal.financial.domain.model.UpdateFinancialAccountCommand;
import com.megaboreal.financial.domain.port.in.CreateFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.DeleteFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.GetFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.in.ListFinancialAccountsUseCase;
import com.megaboreal.financial.domain.port.in.UpdateFinancialAccountUseCase;
import com.megaboreal.financial.domain.port.out.FinancialAccountRepository;
import com.megaboreal.financial.domain.port.out.Messages;
import com.megaboreal.financial.domain.port.out.Metrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FinancialAccountService implements ListFinancialAccountsUseCase,
		CreateFinancialAccountUseCase, GetFinancialAccountUseCase,
		UpdateFinancialAccountUseCase, DeleteFinancialAccountUseCase {

	private final FinancialAccountRepository accountRepository;
	private final Messages messages;
	private final AuditService auditService;
	private final Metrics metrics;

	public FinancialAccountService(FinancialAccountRepository accountRepository, Messages messages,
			AuditService auditService, Metrics metrics) {
		this.accountRepository = accountRepository;
		this.messages = messages;
		this.auditService = auditService;
		this.metrics = metrics;
	}

	@Override
	@Transactional(readOnly = true)
	public List<FinancialAccount> list(UUID organizationId, UUID branchId) {
		if (branchId != null) {
			return accountRepository.findActiveByOrganizationIdAndBranchId(organizationId, branchId);
		}
		return accountRepository.findActiveByOrganizationId(organizationId);
	}

	@Override
	@Transactional
	public FinancialAccount create(UUID organizationId, CreateFinancialAccountCommand command) {
		FinancialAccount account = new FinancialAccount();
		account.setOrganizationId(organizationId);
		account.setTenantId(organizationId);
		account.setBranchId(command.branchId());
		account.setName(requireName(command.name()));
		account.setType(requireType(command.type()));
		account.setBankCode(trimToNull(command.bankCode()));
		account.setAgency(trimToNull(command.agency()));
		account.setAccountNumber(trimToNull(command.accountNumber()));
		account.setCurrency(requireCurrency(command.currency()));
		account.setInitialBalance(requireInitialBalance(command.initialBalance()));
		account.setStatus(AccountStatus.ACTIVE);
		FinancialAccount saved = accountRepository.save(account);
		auditService.record(AuditOperation.CREATE, "FINANCIAL_ACCOUNT",
				saved.getId() != null ? saved.getId().toString() : null, null, saved);
		metrics.increment("financial_accounts_mutation_total", "operation", "create");
		return saved;
	}

	@Override
	@Transactional(readOnly = true)
	public FinancialAccount get(UUID organizationId, UUID accountId) {
		return findAccount(organizationId, accountId);
	}

	@Override
	@Transactional
	public FinancialAccount update(UUID organizationId, UUID accountId, UpdateFinancialAccountCommand command) {
		FinancialAccount account = findAccount(organizationId, accountId);
		FinancialAccount previous = snapshot(account);
		if (command.branchId() != null) {
			account.setBranchId(command.branchId());
		}
		if (command.name() != null) {
			account.setName(requireName(command.name()));
		}
		if (command.type() != null) {
			account.setType(requireType(command.type()));
		}
		if (command.bankCode() != null) {
			account.setBankCode(trimToNull(command.bankCode()));
		}
		if (command.agency() != null) {
			account.setAgency(trimToNull(command.agency()));
		}
		if (command.accountNumber() != null) {
			account.setAccountNumber(trimToNull(command.accountNumber()));
		}
		if (command.currency() != null) {
			account.setCurrency(requireCurrency(command.currency()));
		}
		if (command.initialBalance() != null) {
			account.setInitialBalance(requireInitialBalance(command.initialBalance()));
		}
		if (command.status() != null) {
			account.setStatus(command.status());
		}
		FinancialAccount saved = accountRepository.save(account);
		auditService.record(AuditOperation.UPDATE, "FINANCIAL_ACCOUNT", accountId.toString(),
				previous, saved);
		metrics.increment("financial_accounts_mutation_total", "operation", "update");
		return saved;
	}

	@Override
	@Transactional
	public void delete(UUID organizationId, UUID accountId) {
		FinancialAccount account = findAccount(organizationId, accountId);
		FinancialAccount previous = snapshot(account);
		account.setStatus(AccountStatus.INACTIVE);
		FinancialAccount saved = accountRepository.save(account);
		auditService.record(AuditOperation.DELETE, "FINANCIAL_ACCOUNT", accountId.toString(),
				previous, saved);
		metrics.increment("financial_accounts_mutation_total", "operation", "delete");
	}

	private FinancialAccount snapshot(FinancialAccount source) {
		FinancialAccount copy = new FinancialAccount();
		copy.setId(source.getId());
		copy.setOrganizationId(source.getOrganizationId());
		copy.setTenantId(source.getTenantId());
		copy.setOwnerUserId(source.getOwnerUserId());
		copy.setBranchId(source.getBranchId());
		copy.setName(source.getName());
		copy.setType(source.getType());
		copy.setBankCode(source.getBankCode());
		copy.setAgency(source.getAgency());
		copy.setAccountNumber(source.getAccountNumber());
		copy.setCurrency(source.getCurrency());
		copy.setInitialBalance(source.getInitialBalance());
		copy.setStatus(source.getStatus());
		copy.setCreatedAt(source.getCreatedAt());
		copy.setUpdatedAt(source.getUpdatedAt());
		copy.setVersion(source.getVersion());
		return copy;
	}

	private FinancialAccount findAccount(UUID organizationId, UUID accountId) {
		return accountRepository.findByIdAndOrganizationId(accountId, organizationId)
				.orElseThrow(() -> new DomainException(messages.get("error.account.not.found")));
	}

	private String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new DomainException(messages.get("error.invalid.data"));
		}
		return name.trim();
	}

	private AccountType requireType(AccountType type) {
		if (type == null) {
			throw new DomainException(messages.get("error.invalid.data"));
		}
		return type;
	}

	private BigDecimal requireInitialBalance(BigDecimal initialBalance) {
		if (initialBalance == null) {
			throw new DomainException(messages.get("error.invalid.data"));
		}
		return initialBalance;
	}

	private String requireCurrency(String currency) {
		if (currency == null || currency.isBlank()) {
			throw new DomainException(messages.get("error.account.invalid.currency"));
		}
		String normalized = currency.trim().toUpperCase(Locale.ROOT);
		try {
			Currency.getInstance(normalized);
		} catch (IllegalArgumentException ex) {
			throw new DomainException(messages.get("error.account.invalid.currency"));
		}
		return normalized;
	}

	private String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}
}
