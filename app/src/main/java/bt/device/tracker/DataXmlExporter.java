package bt.device.tracker;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class DataXmlExporter {

	private final SQLiteDatabase db;
	private XmlBuilder xmlBuilder;

	public DataXmlExporter(SQLiteDatabase db) {
		this.db = db;
	}

	public String buildXml(String dbName) {
		this.xmlBuilder = new XmlBuilder();
		this.xmlBuilder.start(dbName);

		String sql = "select * from sqlite_master";
		try (Cursor c = this.db.rawQuery(sql, new String[0])) {
			if (c.moveToFirst()) {
				do {
					int idx = c.getColumnIndex("name");
					if (idx >= 0) {
						String tableName = c.getString(idx);
						if (!tableName.equals("android_metadata")
								&& !tableName.equals("sqlite_sequence")
								&& !tableName.startsWith("uidx")
								&& !tableName.startsWith("sqlite")) {
							this.exportTable(tableName);
						}
					}
				} while (c.moveToNext());
			}
		}
		return this.xmlBuilder.end();
	}

	public void export(String dbName, OutputStream out) throws IOException {
		String xmlString = buildXml(dbName);
		out.write(xmlString.getBytes(StandardCharsets.UTF_8));
		out.flush();
	}

	private void exportTable(final String tableName) {
		this.xmlBuilder.openTable(tableName);
		String sql = "select * from " + tableName;
		try (Cursor c = this.db.rawQuery(sql, new String[0])) {
			if (c.moveToFirst()) {
				int cols = c.getColumnCount();
				do {
					this.xmlBuilder.openRow();
					for (int i = 0; i < cols; i++) {
						this.xmlBuilder.addColumn(c.getColumnName(i), c.getString(i));
					}
					this.xmlBuilder.closeRow();
				} while (c.moveToNext());
			}
		}
		this.xmlBuilder.closeTable();
	}

	static class XmlBuilder {
		private static final String OPEN_XML_STANZA = "<?xml version=\"1.0\" encoding=\"utf-8\"?>";
		private static final String CLOSE_WITH_TICK = "'>";
		private static final String DB_OPEN = "<database name='";
		private static final String DB_CLOSE = "</database>";
		private static final String TABLE_OPEN = "<table name='";
		private static final String TABLE_CLOSE = "</table>";
		private static final String ROW_OPEN = "<row>";
		private static final String ROW_CLOSE = "</row>";
		private static final String COL_OPEN = "<col name='";
		private static final String COL_CLOSE = "</col>";

		private final StringBuilder sb;

		public XmlBuilder() {
			this.sb = new StringBuilder();
		}

		void start(String dbName) {
			this.sb.append(OPEN_XML_STANZA);
			this.sb.append(DB_OPEN).append(dbName).append(CLOSE_WITH_TICK);
		}

		String end() {
			this.sb.append(DB_CLOSE);
			return this.sb.toString();
		}

		void openTable(String tableName) {
			this.sb.append(TABLE_OPEN).append(tableName).append(CLOSE_WITH_TICK);
		}

		void closeTable() {
			this.sb.append(TABLE_CLOSE);
		}

		void openRow() {
			this.sb.append(ROW_OPEN);
		}

		void closeRow() {
			this.sb.append(ROW_CLOSE);
		}

		void addColumn(final String name, final String val) {
			this.sb.append(COL_OPEN).append(name).append(CLOSE_WITH_TICK).append(val).append(COL_CLOSE);
		}
	}
}
