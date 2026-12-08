package com.megaboreal.financial.application.service;

import com.megaboreal.financial.domain.exception.DomainException;
import com.megaboreal.financial.domain.model.AccountStatus;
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

	public FinancialAccountService(FinancialAccountRepository accountRepository, Messages messages) {
		this.accountRepository = accountRepository;
		this.messages = messages;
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
		account.setBranchId(command.branchId());
		account.setName(requireName(command.name()));
		account.setType(requireType(command.type()));
		account.setBankCode(trimToNull(command.bankCode()));
		account.setAgency(trimToNull(command.agency()));
		account.setAccountNumber(trimToNull(command.accountNumber()));
		account.setCurrency(requireCurrency(command.currency()));
		account.setInitialBalance(requireInitialBalance(command.initialBalance()));
		account.setStatus(AccountStatus.ACTIVE);
		return accountRepository.save(account);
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
		return accountRepository.save(account);
	}

	@Override
	@Transactional
	public void delete(UUID organizationId, UUID accountId) {
		FinancialAccount account = findAccount(organizationId, accountId);
		account.setStatus(AccountStatus.INACTIVE);
		accountRepository.save(account);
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
