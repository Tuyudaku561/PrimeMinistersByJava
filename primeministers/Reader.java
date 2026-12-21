package primeministers;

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
		if (records.isEmpty())
		{
			throw new IllegalArgumentException("CSVファイルにヘッダがありません: " + this.filename);
		}

		// 1行目（インデックス0）を属性名（ヘッダ）としてテーブルのAttributesに設定
		Attributes attributes = this.table().attributes();
		attributes.names().clear();
		attributes.names().addAll(records.get(0));

		// 2行目以降をTupleにしてテーブルに追加
		for (int rowIndex = 1; rowIndex < records.size(); rowIndex++)
		{
			List<String> values = records.get(rowIndex);
			if (values.size() == 1 && values.get(0).isEmpty()) { continue; }
			this.table().add(new Tuple(attributes, values));
		}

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
		List<String> record = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean quoted = false;

		for (int index = 0; index < csvString.length(); index++)
		{
			char character = csvString.charAt(index);
			if (quoted)
			{
				if (character == '"')
				{
					if (index + 1 < csvString.length() && csvString.charAt(index + 1) == '"')
					{
						field.append('"');
						index++;
					}
					else
					{
						quoted = false;
					}
				}
				else
				{
					field.append(character);
				}
			}
			else if (character == '"' && field.length() == 0)
			{
				quoted = true;
			}
			else if (character == ',')
			{
				record.add(field.toString());
				field.setLength(0);
			}
			else if (character == '\r' || character == '\n')
			{
				record.add(field.toString());
				records.add(record);
				record = new ArrayList<>();
				field.setLength(0);
				if (character == '\r' && index + 1 < csvString.length() && csvString.charAt(index + 1) == '\n')
				{
					index++;
				}
			}
			else
			{
				field.append(character);
			}
		}

		if (quoted)
		{
			throw new IllegalArgumentException("CSVの引用符が閉じられていません: " + this.filename);
		}
		if (field.length() > 0 || !record.isEmpty())
		{
			record.add(field.toString());
			records.add(record);
		}

		return records;
	}
}
