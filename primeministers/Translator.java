package primeministers;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import condition.Condition;
import condition.Interval;
import condition.ValueHolder;

/**
 * トランスレータ：CSVファイルをHTMLページへと変換するプログラム。
 */
public class Translator extends Object
{
	/**
	 * 和暦表記ではなく西暦年月日を抽出するための正規表現。
	 */
	private static final Pattern DATE_PATTERN = Pattern.compile("(\\d+)年(\\d+)月(\\d+)日");

	/**
	 * CSVに由来するテーブルを記憶するフィールド。
	 */
	private Table inputTable;

	/**
	 * HTMLに由来するテーブルを記憶するフィールド。
	 */
	private Table outputTable;

	/**
	 * 属性リストのクラスを指定したトランスレータのコンストラクタ。
	 * @param classOfAttributes 属性リストのクラス
	 */
	public Translator(Class<? extends Attributes> classOfAttributes)
	{
		super();

		Attributes.flushBaseDirectory();

		try
		{
			Constructor<? extends Attributes> aConstructor = classOfAttributes.getConstructor(String.class);

			this.inputTable = new Table(aConstructor.newInstance("input"));
			this.outputTable = new Table(aConstructor.newInstance("output"));
		}
		catch (NoSuchMethodException |
			   InstantiationException |
			   IllegalAccessException |
			   InvocationTargetException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * 在位日数を計算して、それを文字列にして応答する。
	 * 終了日が空欄（在任中）の場合は実行日までの初日算入日数を計算する。
	 * @param periodString 在位期間の文字列
	 * @return 在位日数の文字列
	 */
	public String computeNumberOfDays(String periodString)
	{
		ValueHolder<String> result = new ValueHolder<>("");

		new Condition(() -> periodString != null && !periodString.trim().isEmpty())
			.ifTrue(validCondition -> {
				String[] parts = periodString.trim().split("[〜～]", -1);
				LocalDate startDate = this.parseDate(parts[0]);

				new Condition(() -> startDate != null)
					.ifTrue(startCondition -> {
						ValueHolder<LocalDate> endDateHolder = new ValueHolder<>(LocalDate.now());
						new Condition(() -> parts.length > 1 && !parts[1].trim().isEmpty())
							.ifTrue(endPartCondition -> {
								LocalDate parsedEndDate = this.parseDate(parts[1]);
								new Condition(() -> parsedEndDate != null)
									.ifTrue(validEndCondition -> endDateHolder.set(parsedEndDate));
							});

						long days = ChronoUnit.DAYS.between(startDate, endDateHolder.get()) + 1L;
						result.set(String.format(Locale.ROOT, "%,d", days));
					});
			});

		return result.get();
	}

	/**
	 * サムネイル画像から画像へ飛ぶためのHTML文字列を作成して、それを応答する。
	 * @param aString 画像の文字列
	 * @param aTuple タプル
	 * @param no 番号
	 * @return サムネイル画像から画像へ飛ぶためのHTML文字列
	 */
	public String computeStringOfImage(String aString, Tuple aTuple, int no)
	{
		ValueHolder<String> result = new ValueHolder<>("");

		new Condition(() -> aString != null && !aString.trim().isEmpty() && aTuple != null)
			.ifTrue(validCondition -> {
				String imagePath = aString.trim();
				Attributes inputAttributes = aTuple.attributes();
				List<String> values = aTuple.values();
				int thumbnailIndex = inputAttributes.indexOfThumbnail();

				ValueHolder<String> thumbnailPathHolder = new ValueHolder<>(imagePath);
				new Condition(() -> thumbnailIndex >= 0 && thumbnailIndex < values.size())
					.ifTrue(thumbIndexCondition -> {
						String candidate = values.get(thumbnailIndex);
						new Condition(() -> candidate != null && !candidate.trim().isEmpty())
							.ifTrue(nonEmptyCondition -> thumbnailPathHolder.set(candidate.trim()));
					});

				String thumbnailPath = thumbnailPathHolder.get();
				File thumbnailFile = new File(inputAttributes.baseDirectory() + thumbnailPath);

				ValueHolder<String> sizeAttributes = new ValueHolder<>("");
				new Condition(() -> thumbnailFile.isFile())
					.ifTrue(fileCondition -> {
						try
						{
							BufferedImage thumbnailImage = ImageIO.read(thumbnailFile);
							new Condition(() -> thumbnailImage != null)
								.ifTrue(imageCondition -> sizeAttributes.set(
									" width=\"" + thumbnailImage.getWidth()
									+ "\" height=\"" + thumbnailImage.getHeight() + "\""
								));
						}
						catch (IOException anException)
						{
							System.err.println("サムネイル画像の読み込みに失敗しました (" + thumbnailFile.getPath() + "): " + anException.getMessage());
						}
					});

				String altText = new File(imagePath).getName();
				String html = "<a name=\"" + no
					+ "\" href=\"" + this.escapeHtmlAttribute(imagePath)
					+ "\"><img class=\"borderless\" src=\"" + this.escapeHtmlAttribute(thumbnailPath)
					+ "\"" + sizeAttributes.get()
					+ " alt=\"" + this.escapeHtmlAttribute(altText)
					+ "\"></a>";
				result.set(html);
			});

		return result.get();
	}

	/**
	 * HTML属性値向けに特殊文字をエスケープする。
	 * @param aString エスケープ対象文字列
	 * @return エスケープ後の文字列
	 */
	private String escapeHtmlAttribute(String aString)
	{
		ValueHolder<String> result = new ValueHolder<>("");
		new Condition(() -> aString != null)
			.ifTrue(condition -> {
				String escaped = aString
					.replace("&", "&amp;")
					.replace("<", "&lt;")
					.replace(">", "&gt;")
					.replace("\"", "&quot;")
					.replace("'", "&#39;");
				result.set(escaped);
			});

		return result.get();
	}

	/**
	 * CSVファイルをHTMLページへ変換する。
	 */
	public void execute()
	{
		// 必要な情報をダウンロードする。
		Downloader aDownloader = new Downloader(this.inputTable);
		aDownloader.perform();

		// CSVに由来するテーブルをHTMLに由来するテーブルへと変換する。
		System.out.println(this.inputTable);
		this.translate();
		System.out.println(this.outputTable);

		// HTMLに由来するテーブルから書き出す。
		Writer aWriter = new Writer(this.outputTable);
		aWriter.perform();

		// ブラウザを立ち上げて閲覧する。
		try
		{
			Attributes attributes = this.outputTable.attributes();
			String fileStringOfHTML = attributes.baseDirectory() + attributes.indexHTML();
			ProcessBuilder aProcessBuilder = new ProcessBuilder("open", "-a", "Safari", fileStringOfHTML);
			aProcessBuilder.start();
		}
		catch (Exception anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * 年月日文字列を LocalDate に変換する。
	 * @param dateString 日付文字列（例：1964年11月9日）
	 * @return 解析できた場合は LocalDate、失敗した場合は null
	 */
	private LocalDate parseDate(String dateString)
	{
		ValueHolder<LocalDate> result = new ValueHolder<>();
		new Condition(() -> dateString != null)
			.ifTrue(condition -> {
				Matcher matcher = DATE_PATTERN.matcher(dateString.trim());
				boolean found = matcher.find();
				new Condition(() -> found)
					.ifTrue(matchCondition -> {
						try
						{
							int year = Integer.parseInt(matcher.group(1));
							int month = Integer.parseInt(matcher.group(2));
							int day = Integer.parseInt(matcher.group(3));
							result.set(LocalDate.of(year, month, day));
						}
						catch (NumberFormatException | DateTimeException anException)
						{
							System.err.println("日付の解析に失敗しました: " + dateString);
						}
					});
			});

		return result.get();
	}

	/**
	 * 属性リストのクラスを受け取って、CSVファイルをHTMLページへと変換するクラスメソッド。
	 * @param classOfAttributes 属性リストのクラス
	 */
	public static void perform(Class<? extends Attributes> classOfAttributes)
	{
		// トランスレータのインスタンスを生成する。
		Translator aTranslator = new Translator(classOfAttributes);
		// トランスレータにCSVファイルをHTMLページへ変換するように依頼する。
		aTranslator.execute();

		return;
	}

	/**
	 * CSVファイルを基にしたテーブルから、HTMLページを基にするテーブルに変換する。
	 */
	public void translate()
	{
		Attributes inputAttributes = this.inputTable.attributes();
		Attributes outputAttributes = this.outputTable.attributes();
		List<String> inputNames = inputAttributes.names();
		List<String> outputKeys = outputAttributes.keys();

		List<String> outputNames = new ArrayList<>();
		Interval<Integer> headerInterval = new Interval<>(
			0,
			colIndex -> colIndex < outputKeys.size(),
			colIndex -> colIndex + 1
		);
		headerInterval.forEach(colIndex -> {
			String key = outputKeys.get(colIndex);
			new Condition(() -> "days".equals(key))
				.ifThenElse(
					daysCondition -> outputNames.add("在位日数"),
					daysCondition -> {
						int inputIndex = inputAttributes.indexOf(key);
						new Condition(() -> inputIndex >= 0 && inputIndex < inputNames.size())
							.ifThenElse(
								foundCondition -> outputNames.add(inputNames.get(inputIndex)),
								foundCondition -> outputNames.add(key)
							);
					}
				);
		});
		outputAttributes.names(outputNames);

		List<Tuple> inputTuples = this.inputTable.tuples();
		Interval<Integer> rowInterval = new Interval<>(
			0,
			rowIndex -> rowIndex < inputTuples.size(),
			rowIndex -> rowIndex + 1
		);
		rowInterval.forEach(rowIndex -> {
			Tuple inputTuple = inputTuples.get(rowIndex);
			List<String> inputValues = inputTuple.values();

			ValueHolder<Integer> noHolder = new ValueHolder<>(rowIndex + 1);
			int noIndex = inputAttributes.indexOfNo();
			new Condition(() -> noIndex >= 0 && noIndex < inputValues.size())
				.ifTrue(noCondition -> {
					try
					{
						noHolder.set(Integer.parseInt(inputValues.get(noIndex).trim()));
					}
					catch (NumberFormatException anException)
					{
						// 数値化できない場合は行番号（1始まり）を維持する
					}
				});

			List<String> outputValues = new ArrayList<>();
			Interval<Integer> colInterval = new Interval<>(
				0,
				colIndex -> colIndex < outputKeys.size(),
				colIndex -> colIndex + 1
			);
			colInterval.forEach(colIndex -> {
				String key = outputKeys.get(colIndex);
				ValueHolder<String> cellValue = new ValueHolder<>("");

				new Condition(() -> "days".equals(key))
					.ifThenElse(
						daysCondition -> {
							int periodIndex = inputAttributes.indexOfPeriod();
							new Condition(() -> periodIndex >= 0 && periodIndex < inputValues.size())
								.ifTrue(periodCondition -> cellValue.set(this.computeNumberOfDays(inputValues.get(periodIndex))));
						},
						daysCondition -> new Condition(() -> "image".equals(key))
							.ifThenElse(
								imageCondition -> {
									int imageIndex = inputAttributes.indexOfImage();
									new Condition(() -> imageIndex >= 0 && imageIndex < inputValues.size())
										.ifTrue(imgIdxCondition -> cellValue.set(
											this.computeStringOfImage(inputValues.get(imageIndex), inputTuple, noHolder.get())
										));
								},
								imageCondition -> {
									int inputIndex = inputAttributes.indexOf(key);
									new Condition(() -> inputIndex >= 0 && inputIndex < inputValues.size())
										.ifTrue(foundCondition -> cellValue.set(inputValues.get(inputIndex)));
								}
							)
					);

				outputValues.add(cellValue.get());
			});

			Tuple outputTuple = new Tuple(outputAttributes, outputValues);
			this.outputTable.add(outputTuple);
		});

		return;
	}
}