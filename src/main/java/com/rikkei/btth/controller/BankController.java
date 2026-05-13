package com.rikkei.btth.controller;

import com.rikkei.btth.dto.TransferRequest;
import com.rikkei.btth.service.BankingService;
import com.rikkei.btth.service.TransferException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping
public class BankController {

    private final BankingService bankingService;

    public BankController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @GetMapping("/accounts")
    public String listAccounts(Model model) {
        model.addAttribute("accounts", bankingService.getAccounts());
        return "accounts";
    }

    @GetMapping("/transfer")
    public String showTransferForm(Model model) {
        if (!model.containsAttribute("transferRequest")) {
            model.addAttribute("transferRequest", new TransferRequest());
        }
        model.addAttribute("accounts", bankingService.getAccounts());
        return "transfer";
    }

    @PostMapping("/transfer")
    public String handleTransfer(@Valid @ModelAttribute("transferRequest") TransferRequest request,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes,
                                 @RequestParam(value = "simulateFailure", required = false) boolean simulateFailure) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("accounts", bankingService.getAccounts());
            return "transfer";
        }
        try {
            bankingService.transferMoney(request.getFromAccountId(), request.getToAccountId(), request.getAmount(), simulateFailure);
            redirectAttributes.addFlashAttribute("message", "Transfer successful.");
            return "redirect:/accounts";
        } catch (TransferException ex) {
            model.addAttribute("accounts", bankingService.getAccounts());
            model.addAttribute("error", ex.getMessage());
            return "transfer";
        }
    }

    @GetMapping("/logs")
    public String listLogs(Model model) {
        model.addAttribute("logs", bankingService.getLogs());
        return "logs";
    }

    @GetMapping("/cache-demo")
    public String cacheDemo(@RequestParam("accountId") Long accountId,
                            RedirectAttributes redirectAttributes) {
        bankingService.demonstrateFirstLevelCache(accountId);
        redirectAttributes.addFlashAttribute("message", "Check SQL logs: account loaded twice, query runs once.");
        return "redirect:/accounts";
    }
}

