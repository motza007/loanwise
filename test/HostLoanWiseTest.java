import com.pmdeveloper.loanwise.LoanMathCore;
import com.pmdeveloper.loanwise.OoxmlWriter;
import java.io.File;
import java.util.*;

public class HostLoanWiseTest {
    public static void main(String[] args) throws Exception {
        // 1. Mortgage extra payment savings math
        LoanMathCore.LoanSummary sum = LoanMathCore.simulateMortgage(3000000, 4.2, 30, 5000);
        assert Math.abs(sum.baseMonthlyPayment - 14670.5) < 5.0 : "PMT off: " + sum.baseMonthlyPayment;
        assert sum.prepayMonths < 240 && sum.interestSaved > 650000 : "Prepay savings off: months=" + sum.prepayMonths + " saved=" + sum.interestSaved;

        // 2. Newton-Raphson flat-rate to effective APR (~3% flat 5yr -> ~5.64% APR)
        double apr = LoanMathCore.solveEffectiveAprFromFlat(600000, 3.0, 5);
        assert apr > 5.4 && apr < 5.9 : "Effective APR off: " + apr;

        // 3. LoanWise .xlsx schedule export
        File out = File.createTempFile("loanwise_", ".xlsx");
        OoxmlWriter.writeWorkbook(out, "Amortization", Arrays.asList(
            Arrays.asList("Month", "Payment", "Balance"),
            Arrays.asList("1", "14670.52", "2995829.48")
        ));
        assert out.exists() && out.length() > 750 : "XLSX failed";
        out.delete();

        System.out.println("HostLoanWiseTest: ALL 3 TESTS PASSED");
    }
}
