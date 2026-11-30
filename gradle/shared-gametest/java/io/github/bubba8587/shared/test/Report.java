// dte:A2
package io.github.bubba8587.shared.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A text report written by a report game test (specs/quality.md "Reports"); tools/report.py runs and prints it. */
public final class Report {
	private final String name;
	private final StringBuilder out = new StringBuilder();
	private final List<String> flags = new ArrayList<>();

	private Report(String name) {
		this.name = name;
	}

	/** A report named after its file (build/reports/bubba/{name}.md) and the spec block it fills. */
	public static Report named(String name) {
		return new Report(name);
	}

	public Report line(String text) {
		out.append(text).append('\n');
		return this;
	}

	public Report blank() {
		return line("");
	}

	/** A markdown table. */
	public Report table(List<String> header, List<List<String>> rows) {
		line("| " + String.join(" | ", header) + " |");
		line("|" + "---|".repeat(header.size()));
		for (List<String> row : rows) {
			line("| " + String.join(" | ", row) + " |");
		}
		return blank();
	}

	/** A line under "Check these" at the end: a number that looks wrong (far from vanilla, out of its range). */
	public Report flag(String text) {
		flags.add(text);
		return this;
	}

	/** Two significant decimals at most, trailing zeros dropped. */
	public static String num(double v) {
		String s = String.format(Locale.ROOT, "%.2f", v);
		return s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
	}

	/** "ours (vanilla)" with the ratio, the shape every tuning table uses. */
	public static String vs(double ours, double vanilla) {
		if (vanilla == 0) {
			return num(ours) + " (0)";
		}
		return num(ours) + " (" + num(vanilla) + ", x" + num(ours / vanilla) + ")";
	}

	/** Writes the file; with no -Preport run (a milestone or core test calling this) it writes nothing. */
	public void write() {
		String dir = System.getProperty("bubba.reportDir");
		if (dir == null) {
			return;
		}
		StringBuilder text = new StringBuilder(out);
		if (!flags.isEmpty()) {
			text.append("**Check these:**\n");
			for (String f : flags) {
				text.append("- ").append(f).append('\n');
			}
		}
		try {
			Path path = Path.of(dir, name + ".md");
			Files.createDirectories(path.getParent());
			Files.writeString(path, text.toString().stripTrailing() + "\n");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
