package com.pmdeveloper.loanwise;

import java.util.*;

public final class LoanMathCore {
    private LoanMathCore() {}

    public static final class AmortRow {
        public final int month;
        public final double payment, principal, interest, balance;
        public AmortRow(int m, double pmt, double pr, double intr, double bal) {
            this.month = m; this.payment = pmt; this.principal = pr; this.interest = intr; this.balance = bal;
        }
    }

    public static final class LoanSummary {
        public final double baseMonthlyPayment;
        public final double baseTotalInterest;
        public final double prepayTotalInterest;
        public final double interestSaved;
        public final int baseMonths;
        public final int prepayMonths;
        public final List<AmortRow> schedule;

        public LoanSummary(double basePmt, double baseIntr, double prepayIntr, double saved, int bM, int pM, List<AmortRow> sched) {
            this.baseMonthlyPayment = basePmt; this.baseTotalInterest = baseIntr;
            this.prepayTotalInterest = prepayIntr; this.interestSaved = saved;
            this.baseMonths = bM; this.prepayMonths = pM; this.schedule = sched;
        }
    }

    public static double monthlyPayment(double principal, double annualRatePct, int months) {
        if (principal <= 0 || months <= 0) return 0.0;
        double r = (annualRatePct / 100.0) / 12.0;
        if (r < 1e-9) return principal / months;
        double pow = Math.pow(1.0 + r, months);
        return principal * (r * pow) / (pow - 1.0);
    }

    public static LoanSummary simulateMortgage(double principal, double annualRatePct, int years, double extraMonthly) {
        int months = Math.max(1, years * 12);
        double pmt = monthlyPayment(principal, annualRatePct, months);
        double r = Math.max(0.0, annualRatePct / 100.0) / 12.0;
        double baseIntr = Math.max(0.0, pmt * months - principal);

        double bal = principal;
        double prepIntr = 0.0;
        int m = 0;
        List<AmortRow> rows = new ArrayList<>();
        double extra = Math.max(0.0, extraMonthly);
        while (bal > 0.01 && m < months + 120) {
            m++;
            double intr = bal * r;
            double totalAvail = pmt + extra;
            double princ = Math.min(bal, totalAvail - intr);
            if (princ <= 0) princ = Math.min(bal, pmt);
            bal = Math.max(0.0, bal - princ);
            prepIntr += intr;
            rows.add(new AmortRow(m, princ + intr, princ, intr, bal));
        }
        double saved = Math.max(0.0, baseIntr - prepIntr);
        return new LoanSummary(pmt, baseIntr, prepIntr, saved, months, m, rows);
    }

    /**
     * Newton-Raphson solver converting flat interest rate (e.g. car loan) to effective APR %.
     */
    public static double solveEffectiveAprFromFlat(double principal, double flatRatePct, int years) {
        int n = Math.max(1, years * 12);
        double totalIntr = principal * (flatRatePct / 100.0) * years;
        double pmt = (principal + totalIntr) / n;
        if (totalIntr <= 0.001) return 0.0;

        double r = (flatRatePct * 1.85 / 100.0) / 12.0; // initial monthly guess
        for (int iter = 0; iter < 40; iter++) {
            double pow = Math.pow(1.0 + r, -n);
            double f = (pmt * (1.0 - pow) / r) - principal;
            double dPow = -n * Math.pow(1.0 + r, -n - 1);
            double fp = pmt * ((r * (-dPow) - (1.0 - pow)) / (r * r));
            if (Math.abs(fp) < 1e-9) break;
            double next = r - f / fp;
            if (next <= 1e-7) next = r * 0.5;
            if (Math.abs(next - r) < 1e-9) { r = next; break; }
            r = next;
        }
        return r * 12.0 * 100.0;
    }
}
