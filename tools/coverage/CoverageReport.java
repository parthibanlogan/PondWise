import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.tools.ExecFileLoader;
import org.jacoco.report.DirectorySourceFileLocator;
import org.jacoco.report.FileMultiReportOutput;
import org.jacoco.report.IReportVisitor;
import org.jacoco.report.csv.CSVFormatter;
import org.jacoco.report.html.HTMLFormatter;

/**
 * Local coverage report (the GitHub workflow uses the JaCoCo Maven plugin instead):
 *   java -cp tools/coverage:JACOCO_JARS CoverageReport build/jacoco.exec build/classes src/main/java build/coverage
 */
public final class CoverageReport {

    public static void main(String[] args) throws IOException {
        ExecFileLoader loader = new ExecFileLoader();
        loader.load(new File(args[0]));
        CoverageBuilder builder = new CoverageBuilder();
        new Analyzer(loader.getExecutionDataStore(), builder).analyzeAll(new File(args[1]));
        IBundleCoverage bundle = builder.getBundle("PondWise");
        File out = new File(args[3]);
        out.mkdirs();
        IReportVisitor html = new HTMLFormatter().createVisitor(new FileMultiReportOutput(out));
        html.visitInfo(loader.getSessionInfoStore().getInfos(),
                loader.getExecutionDataStore().getContents());
        html.visitBundle(bundle, new DirectorySourceFileLocator(new File(args[2]), "UTF-8", 4));
        html.visitEnd();
        IReportVisitor csv = new CSVFormatter().createVisitor(
                new FileOutputStream(new File(out, "coverage.csv")));
        csv.visitInfo(loader.getSessionInfoStore().getInfos(),
                loader.getExecutionDataStore().getContents());
        csv.visitBundle(bundle, null);
        csv.visitEnd();
        print("Lines", bundle.getLineCounter());
        print("Branches", bundle.getBranchCounter());
        print("Methods", bundle.getMethodCounter());
        print("Classes", bundle.getClassCounter());
        for (IClassCoverage c : builder.getClasses()) {
            ICounter l = c.getLineCounter();
            if (l.getTotalCount() > 0 && l.getCoveredRatio() < 0.6) {
                System.out.println("  low: " + c.getName() + " " + l.getCoveredCount() + "/" + l.getTotalCount());
            }
        }
    }

    private static void print(String name, ICounter c) {
        System.out.println(name + ": " + c.getCoveredCount() + " of " + c.getTotalCount() + " ("
                + Math.round(100.0 * c.getCoveredRatio()) + "%)");
    }
}
