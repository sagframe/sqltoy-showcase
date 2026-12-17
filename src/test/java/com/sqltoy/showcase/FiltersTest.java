package com.sqltoy.showcase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.sagacity.sqltoy.dao.LightDao;
import org.sagacity.sqltoy.model.MapKit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * The &lt;filters&gt; toolbox: server-side parameter conditioning before the SQL assembles.
 */
@SpringBootTest(classes = ShowcaseApplication.class)
class FiltersTest {

	@Autowired
	LightDao lightDao;

	private List<Object[]> find(Map<String, Object> params) {
		return find("sc_filters_case", params);
	}

	private List<Object[]> find(String sqlId, Map<String, Object> params) {
		@SuppressWarnings("rawtypes")
		List rows = lightDao.find(sqlId, params);
		List<Object[]> out = new java.util.ArrayList<Object[]>();
		for (Object r : rows) {
			out.add((r instanceof Object[]) ? (Object[]) r : ((List) r).toArray());
		}
		return out;
	}

	@Test
	void eqTurnsSentinelIntoNull() {
		// organId = -1 (the "all" dropdown option) is turned into null -> the condition drops
		assertEquals(4, find(MapKit.keys("organId").values("-1")).size());
		// a real organ filters
		assertEquals(2, find(MapKit.keys("organId").values("100005")).size());
	}

	@Test
	void toDateParsesAndShifts() {
		// end date is a STRING; <to-date> parses it and shifts +1 day, so TRANS_DATE < endDate+1
		Map<String, Object> params = MapKit.keys("beginDate", "endDate").values("2026-01-01", "2026-02-20");
		List<Object[]> rows = find(params);
		System.out.println("date-range rows: " + rows.size());
		assertEquals(2, rows.size());
	}

	@Test
	void primaryMakesOneConditionDominate() {
		// both organId and orderId given: <primary> keeps ONLY orderId filtering
		Map<String, Object> params = MapKit.keys("organId", "orderId").values("100007", "O0001");
		List<Object[]> rows = find(params);
		assertEquals(1, rows.size());
		assertEquals("O0001", rows.get(0)[0]);
	}

	@Test
	void cacheArgReverseMatchesNameToCodes() {
		// no LIKE against the staff table: the name is reverse-matched via the staffIdName
		// translate cache into precise staff ids. The alias :staffIds is declared by the SQL
		// itself (sc_cache_arg_case) — required since 6.0.20: an alias absent from the SQL's
		// own params is a configuration error and fails loudly instead of silently no-oping.
		Map<String, Object> params = MapKit.keys("staffName").values("Alice");
		List<Object[]> rows = find("sc_cache_arg_case", params);
		assertEquals(1, rows.size());
		assertEquals("Alice Chen", rows.get(0)[1]);
	}
}
