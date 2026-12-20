package primeministers;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import condition.Condition;
import condition.Interval;
import condition.ValueHolder;
import utility.ImageUtility;

/**
 * ダウンローダ：CSVファイル・画像ファイル・サムネイル画像ファイルをダウンロードする。
 */
public class Downloader extends IO
{
	/**
	 * ダウンローダのコンストラクタ。
	 * @param aTable テーブル
	 */
	public Downloader(Table aTable)
	{
		super(aTable);

		return;
	}

	/**
	 * ダウンロードしたCSVファイルの保存先パスを応答する。
	 * @return CSVファイルのローカルパス
	 */
	private String csvFilePath()
	{
		String csvUrl = this.attributes().csvUrl();
		int lastSlashIndex = csvUrl.lastIndexOf('/');
		ValueHolder<String> fileName = new ValueHolder<>(csvUrl);

		new Condition(() -> lastSlashIndex >= 0 && lastSlashIndex < csvUrl.length() - 1)
			.ifTrue(condition -> fileName.set(csvUrl.substring(lastSlashIndex + 1)));

		return this.attributes().baseDirectory() + fileName.get();
	}

	/**
	 * URL文字列の先頭が http:// であれば https:// に変換して応答する。
	 * @param urlString URL文字列
	 * @return 変換後のURL文字列
	 */
	private String toHttpsUrl(String urlString)
	{
		return urlString.replaceFirst("^http://", "https://");
	}

	/**
	 * CSVファイルをダウンロードしてローカルに保存する。
	 */
	public void downloadCSV()
	{
		String csvUrl = this.attributes().csvUrl();
		String targetUrl = this.toHttpsUrl(csvUrl);
		List<String> csvLines = IO.readTextFromURL(targetUrl);

		new Condition(() -> csvLines != null && !csvLines.isEmpty())
			.ifThenElse(
				condition -> {
					File csvFile = new File(this.csvFilePath());
					this.ensureParentDirectory(csvFile);
					IO.writeText(csvLines, csvFile);
				},
				condition -> System.err.println("CSVのダウンロードに失敗しました: " + targetUrl)
			);

		return;
	}

	/**
	 * 画像群をダウンロードする。
	 */
	public void downloadImages()
	{
		int indexOfImage = this.attributes().indexOfImage();
		this.downloadPictures(indexOfImage);

		return;
	}

	/**
	 * 画像群またはサムネイル画像群をダウンロードする。
	 * @param indexOfPicture 画像列またはサムネイル画像列のインデックス
	 */
	private void downloadPictures(int indexOfPicture)
	{
		new Condition(() -> indexOfPicture >= 0)
			.ifTrue(validIndexCondition -> {
				String baseUrl = this.attributes().baseUrl();
				String baseDirectory = this.attributes().baseDirectory();
				List<Tuple> tuples = this.tuples();

				Interval<Integer> rowInterval = new Interval<>(
					0,
					rowIndex -> rowIndex < tuples.size(),
					rowIndex -> rowIndex + 1
				);

				rowInterval.forEach(rowIndex -> {
					List<String> values = tuples.get(rowIndex).values();
					new Condition(() -> indexOfPicture < values.size())
						.ifTrue(columnCondition -> {
							String rawPath = values.get(indexOfPicture);
							new Condition(() -> rawPath != null && !rawPath.trim().isEmpty())
								.ifTrue(pathCondition -> {
									String trimmedPath = rawPath.trim();
									ValueHolder<String> relativePath = new ValueHolder<>(trimmedPath);
									new Condition(() -> trimmedPath.startsWith("/"))
										.ifTrue(slashCondition -> relativePath.set(trimmedPath.substring(1)));

									String imageUrl = this.toHttpsUrl(baseUrl + relativePath.get());
									File outputFile = new File(baseDirectory + relativePath.get());

									new Condition(() -> !outputFile.isFile() || outputFile.length() == 0L)
										.ifTrue(missingCondition -> {
											BufferedImage anImage = ImageUtility.readImageFromURL(imageUrl);
											new Condition(() -> anImage != null)
												.ifThenElse(
													imageCondition -> {
														this.ensureParentDirectory(outputFile);
														ImageUtility.writeImage(anImage, outputFile);
													},
													imageCondition -> System.err.println("画像のダウンロードに失敗しました: " + imageUrl)
												);
										});
								});
						});
				});
			});

		return;
	}

	/**
	 * サムネイル画像群をダウンロードする。
	 */
	public void downloadThumbnails()
	{
		int indexOfThumbnail = this.attributes().indexOfThumbnail();
		this.downloadPictures(indexOfThumbnail);

		return;
	}

	/**
	 * 保存先ファイルの親ディレクトリが存在しなければ作成する。
	 * @param targetFile 保存先ファイル
	 */
	private void ensureParentDirectory(File targetFile)
	{
		File parentDirectory = targetFile.getParentFile();
		new Condition(() -> parentDirectory != null && !parentDirectory.exists())
			.ifTrue(condition -> parentDirectory.mkdirs());

		return;
	}

	/**
	 * CSVファイルをダウンロードしてテーブルに読み込み、画像群とサムネイル画像群をダウンロードする。
	 */
	public void perform()
	{
		this.downloadCSV();

		File csvFile = new File(this.csvFilePath());
		new Condition(() -> csvFile.isFile() && csvFile.length() > 0L)
			.ifTrue(condition -> {
				Reader aReader = new Reader(this.table(), csvFile.getPath());
				aReader.perform();
				this.downloadImages();
				this.downloadThumbnails();
			});

		return;
	}
}