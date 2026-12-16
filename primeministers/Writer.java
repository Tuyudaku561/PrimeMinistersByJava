package primeministers;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Calendar;
import utility.StringUtility;
import condition.Interval;
import condition.Condition;
import java.util.function.Consumer;

/**
 * ライタ：情報のテーブルをHTMLページとして書き出す。
 */
public class Writer extends IO
{
	/**
	 * ライタのコンストラクタ。
	 * @param aTable テーブル
	 */
	public Writer(Table aTable)
	{
		super(aTable);

		return;
	}

	/**
	 * HTMLページを基にするテーブルからインデックスファイル(index.html)に書き出す。
	 */
	public void perform()
	{
		try
		{
			Attributes attributes = this.attributes();
			String fileStringOfHTML = attributes.baseDirectory() + attributes.indexHTML();
			File aFile = new File(fileStringOfHTML);
			FileOutputStream outputStream = new FileOutputStream(aFile);
			OutputStreamWriter outputWriter = new OutputStreamWriter(outputStream, StringUtility.encodingSymbol());
			BufferedWriter aWriter = new BufferedWriter(outputWriter);

			this.writeHeaderOn(aWriter);
			this.writeTableBodyOn(aWriter);
			this.writeFooterOn(aWriter);

			aWriter.close();
		}
		catch (UnsupportedEncodingException | FileNotFoundException anException) { anException.printStackTrace(); }
		catch (IOException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * 属性リストを書き出す。
	 * @param aWriter ライタ
	 */
	public void writeAttributesOn(BufferedWriter aWriter)
	{	
		try
		{
		List<String> names = this.attributes().names();
		aWriter.write("<tr>\n");

		Consumer<Integer> loopPassage = it -> { 
			try {
            aWriter.write("<td class=\"center-pink\"><strong>" + IO.htmlCanonicalString(names.get(it)) + "</strong></td>\n");
        } catch (IOException anException) {
            anException.printStackTrace();
        }};
		Interval<Integer> anInterval = new Interval<>(0, row_index -> row_index < names.size(), row_index -> row_index+1);
		anInterval.forEach(loopPassage);
		aWriter.write("</tr>\n");
		}
		catch (UnsupportedEncodingException | FileNotFoundException anException) { anException.printStackTrace(); }
		catch (IOException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * フッタを書き出す。
	 * @param aWriter ライタ
	 */
	public void writeFooterOn(BufferedWriter aWriter)
	{
		try{
		Calendar now = Calendar.getInstance();
		int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1; 
        int day = now.get(Calendar.DATE);
        int hour = now.get(Calendar.HOUR_OF_DAY); 
        int minute = now.get(Calendar.MINUTE);
        int second = now.get(Calendar.SECOND);
		String dateTime = String.format("%04d/%02d/%02d %02d:%02d:%02d", year, month, day, hour, minute, second);
		aWriter.write("<hr>");
		aWriter.write("<div class='right-small'>Created by MIYAGAWA Ryo, INOUE Genki, KOJIMA kazuya  (CSV2HTML written by Java) "+dateTime+"</div>");
		}
		catch (UnsupportedEncodingException | FileNotFoundException anException) { anException.printStackTrace(); }
		catch (IOException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * ヘッダを書き出す。
	 * @param aWriter ライタ
	 */
	public void writeHeaderOn(BufferedWriter aWriter) 
	{	
		try
		{
		String title = this.attributes().titleString();
		title = IO.htmlCanonicalString(title);//セキュリティの無害化処理
        aWriter.write("<meta http-equiv=\"Content-Style-Type\" content=\"text/css\">\n");
        aWriter.write("<title>テストページ</title>");
		aWriter.write("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\">\n");
		aWriter.write("<meta http-equiv=\"Content-Script-Type\" content=\"text/javascript\">\n");
		aWriter.write("<meta name=\"keywords\" content=\""+title+"\">\n");
		aWriter.write("<meta name=\"description\" content=\""+title+"\">\n");
		aWriter.write("<meta name=\"author\" content=\"AOKI Atsushi\">\n");
		aWriter.write("<link rel=\"index\" href=\"index.html\">\n");
		aWriter.write("""
			<style type="text/css"><!--
body {
	background-color : #ffffff;
	margin : 20px;
	padding : 10px;
	font-family : serif;
	font-size : 10pt;
}
a {
	text-decoration : underline;
	color : #000000;
}
a:link {
	background-color : #ffddbb;
}
a:visited {
	background-color : #ccffcc;
}
a:hover {
	background-color : #dddddd;
}
a:active {
	background-color : #dddddd;
}
div.belt {
	background-color : #eeeeee;
	padding : 0px 4px;
}
div.right-small {
	text-align : right;
	font-size : 8pt;
}
img.borderless {
	border-width : 0px;
	vertical-align : middle;
}
table.belt {
	border-style : solid;
	border-width : 0px;
	border-color : #000000;
	background-color : #ffffff;
	padding : 0px 0px;
	width : 100%;
}
table.content {
	border-style : solid;
	border-width : 0px;
	border-color : #000000;
	padding : 2px 2px;
}
td.center-blue {
	padding : 2px 2px;
	text-align : center;
	background-color : #ddeeff;
}
td.center-pink {
	padding : 2px 2px;
	text-align : center;
	background-color : #ffddee;
}
td.center-yellow {
	padding : 2px 2px;
	text-align : center;
	background-color : #ffffcc;
}
-->
</style>
""");
		aWriter.write("<title>"+ title +"</title>\n");
		}
		catch (UnsupportedEncodingException | FileNotFoundException anException) { anException.printStackTrace(); }
		catch (IOException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * ボディを書き出す。
	 * @param aWriter ライタ
	 */
	public void writeTableBodyOn(BufferedWriter aWriter)
	{	
		try
		{
		String caption = this.attributes().captionString();
		aWriter.write("<div class=\"belt\">\n");
		aWriter.write("<h2>" + caption + "</h2>\n");
		aWriter.write("</div>\n");
		aWriter.write("<table class=\"belt\" summary=\"table\">\n");
		aWriter.write("<tbody>\n");
		aWriter.write("<tr>\n");
		aWriter.write("<td>\n");
		aWriter.write("<table class=\"content\" summary=\"table\">\n");
		aWriter.write("<tbody>\n");
		this.writeAttributesOn(aWriter);
		this.writeTuplesOn(aWriter);
		aWriter.write("</tbody>\n");
		aWriter.write("</table>\n");
		aWriter.write("</td>\n");
		aWriter.write("</tr>\n");
		aWriter.write("</tbody>\n");
		aWriter.write("</table>\n");
		}
		catch (UnsupportedEncodingException | FileNotFoundException anException) { anException.printStackTrace(); }
		catch (IOException anException) { anException.printStackTrace(); }

		return;
	}

	/**
	 * タプル群を書き出す。
	 * @param aWriter ライタ
	 */
	public void writeTuplesOn(BufferedWriter aWriter)
	{
	List<Tuple> tuples = this.tuples();
	List<String> keys = this.attributes().keys();
	
	List<Integer> image_index = new ArrayList<>();
	Condition is_in_image = new Condition(() -> keys.contains("image"));
	is_in_image.ifThenElse(
		condition -> image_index.add(keys.indexOf("image")),
		condition -> image_index.add(-1)
	);

	Consumer<Integer> loopPassage = row_idx -> { 
		try {
			List<String> values = tuples.get(row_idx).values();
			
			String[] tdClass = new String[1];
			Condition isPositive = new Condition(() -> row_idx % 2 == 0);
			isPositive.ifThenElse(
				condition -> tdClass[0] = "center-blue",
				condition -> tdClass[0] = "center-yellow"
			);
			aWriter.write("<tr>\n");

			Consumer<Integer> col_loopPassage = col_idx -> { 
				Condition isImageColumn = new Condition(() -> col_idx.equals(image_index.get(0)));
				isImageColumn.ifThenElse(
					condition -> {
						try {
							aWriter.write("<td class=\"" + tdClass[0] + "\">" + values.get(col_idx) + "</td>\n");
						} catch (IOException anException) {
							anException.printStackTrace();
						}
					},
					condition -> {
						try {
							aWriter.write("<td class=\"" + tdClass[0] + "\">" + IO.htmlCanonicalString(values.get(col_idx)) + "</td>\n");
						} catch (IOException anException) {
							anException.printStackTrace();
						}
					}
				);
			}; 

			
			Interval<Integer> colInterval = new Interval<>(0, col_index -> col_index < values.size(), col_index -> col_index + 1);
			colInterval.forEach(col_loopPassage);

			aWriter.write("</tr>\n");
		} catch (IOException anException) {
			anException.printStackTrace();
		}
	};

	Interval<Integer> anInterval = new Interval<>(0, row_index -> row_index < tuples.size(), row_index -> row_index + 1);
	anInterval.forEach(loopPassage);

	return;
	}
}