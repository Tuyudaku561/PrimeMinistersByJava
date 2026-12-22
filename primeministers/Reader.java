package primeministers;

import condition.Condition;
import condition.Interval;
import condition.ValueHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * リーダ：情報を記したCSVファイルを読み込んでテーブルに仕立て上げる。
 */
public class Reader extends IO
{
	String filename;
	/**
	 * リーダのコンストラクタ。
	 * @param aTable テーブル
	 */
	public Reader(Table aTable, String filename)
	{
		super(aTable);
		this.filename = filename;
		return;
	}

	/**
	 * ダウンロードしたCSVファイルを読み込む。
	 */
	public void perform()
	{
		List<String> csvLines = IO.readTextFromFile(this.filename);
		List<List<String>> records = this.parseCsv(String.join("\n", csvLines));
		new Condition(records::isEmpty).ifTrue(condition -> {
			throw new IllegalArgumentException("CSVファイルにヘッダがありません: " + this.filename);
		});

		// 1行目（インデックス0）を属性名（ヘッダ）としてテーブルのAttributesに設定
		Attributes attributes = this.table().attributes();
		attributes.names().clear();
		attributes.names().addAll(records.get(0));

		// 2行目以降をTupleにしてテーブルに追加
		new Interval<Integer>(
			1,
			rowIndex -> rowIndex < records.size(),
			rowIndex -> rowIndex + 1
		).forEach(rowIndex -> {
			List<String> values = records.get(rowIndex);
			new Condition(() -> values.size() != 1 || !values.get(0).isEmpty())
				.ifTrue(condition -> this.table().add(new Tuple(attributes, values)));
		});

		return;
	}

	/**
	 * 引用符で囲まれたカンマや改行を含むCSV文字列をレコードに分解する。
	 * @param csvString CSV文字列
	 * @return レコード群
	 */
	private List<List<String>> parseCsv(String csvString)
	{
		List<List<String>> records = new ArrayList<>();
		ValueHolder<List<String>> record = new ValueHolder<>(new ArrayList<>());
		StringBuilder field = new StringBuilder();
		ValueHolder<Boolean> quoted = new ValueHolder<>(false);
		ValueHolder<Integer> index = new ValueHolder<>(0);

		new Condition(() -> index.get() < csvString.length()).whileTrue(condition -> {
			char character = csvString.charAt(index.get());
			new Condition(quoted::get).ifThenElse(isQuoted -> {
				new Condition(() -> character == '"').ifThenElse(doubleQuote -> {
					new Condition(() -> index.get() + 1 < csvString.length() && csvString.charAt(index.get() + 1) == '"')
						.ifThenElse(escapedQuote -> {
							field.append('"');
							index.setDo(value -> value + 1);
						}, closingQuote -> quoted.set(false));
				}, otherQuotedCharacter -> {
					field.append(character);
				});
			}, unquoted -> {
				new Condition(() -> character == '"' && field.length() == 0).ifThenElse(openingQuote -> {
					quoted.set(true);
				}, notOpeningQuote -> {
					new Condition(() -> character == ',').ifThenElse(comma -> {
						record.get().add(field.toString());
						field.setLength(0);
					}, notComma -> {
						new Condition(() -> character == '\r' || character == '\n').ifThenElse(lineEnding -> {
							record.get().add(field.toString());
							records.add(record.get());
							record.set(new ArrayList<>());
							field.setLength(0);
							new Condition(() -> character == '\r' && index.get() + 1 < csvString.length() && csvString.charAt(index.get() + 1) == '\n')
								.ifTrue(carriageReturnLineFeed -> index.setDo(value -> value + 1));
						}, otherCharacter -> field.append(character));
					});
				});
			});
			index.setDo(value -> value + 1);
		});

		new Condition(quoted::get).ifTrue(condition -> {
			throw new IllegalArgumentException("CSVの引用符が閉じられていません: " + this.filename);
		});
		new Condition(() -> field.length() > 0 || !record.get().isEmpty()).ifTrue(condition -> {
			record.get().add(field.toString());
			records.add(record.get());
		});

		return records;
	}
}
