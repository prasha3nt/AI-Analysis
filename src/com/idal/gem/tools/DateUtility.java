/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Duration;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class DateUtility {
	private static final Logger LOGGER = LogManager.getLogger(DateUtility.class.getName());
	private static final int NO_OF_DAY_IN_WEEK = 7;
	private static final int NO_OF_DAY_IN_MONTH = 30;
	private static final int NO_OF_DAY_IN_YEAR = 365;

	enum DurationUnits {
		DAY, DAILY, WEEK, WEEKLY, MONTH, MONTHLY, YEAR, YEARLY
	}

	private DateUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	private static Date getWeekStartDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getWeekStartDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_WEEK, cal.getActualMinimum(Calendar.DAY_OF_WEEK));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getWeekStartDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	private static Date getWeekEndDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getWeekEndDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_WEEK, cal.getActualMaximum(Calendar.DAY_OF_WEEK));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getWeekEndDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	private static Date getMonthStartDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getMonthStartDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_MONTH, cal.getActualMinimum(Calendar.DAY_OF_MONTH));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getMonthStartDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	private static Date getMonthEndDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getMonthEndDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getMonthEndDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	private static Date getYearStartDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getYearStartDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_YEAR, cal.getActualMinimum(Calendar.DAY_OF_YEAR));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getYearStartDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	private static Date getYearEndDate(Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getYearEndDate : pDate : " + pDate);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.set(Calendar.DAY_OF_YEAR, cal.getActualMaximum(Calendar.DAY_OF_YEAR));
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getYearEndDate : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	public static Date getEndDateByUnit(Date pDate, String pUnit) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getEndDateByUnit : pDate : " + pDate + ", pUnit : " + pUnit);

		Date calculatedDate = null;
		if (pDate != null && StringUtils.isNotBlank(pUnit))
			if (pUnit.equalsIgnoreCase(DurationUnits.WEEK.toString()) || pUnit.equalsIgnoreCase(DurationUnits.WEEKLY.toString()))
				calculatedDate = getWeekEndDate(pDate);
			else if (pUnit.equalsIgnoreCase(DurationUnits.MONTH.toString()) || pUnit.equalsIgnoreCase(DurationUnits.MONTHLY.toString()))
				calculatedDate = getMonthEndDate(pDate);
			else if (pUnit.equalsIgnoreCase(DurationUnits.YEAR.toString()) || pUnit.equalsIgnoreCase(DurationUnits.YEARLY.toString()))
				calculatedDate = getYearEndDate(pDate);

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getEndDateByUnit : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	public static Date getEndDateByDuration(Date pDate, Duration pDuration, boolean pIsCreated) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getEndDateByDuration : pDate : " + pDate + ", pDuration : " + pDuration);

		Date calculatedDate = null;
		if (pDate != null && pDuration != null && StringUtils.isNotBlank(pDuration.getUnit()) && pDuration.getValue() != null)
			calculatedDate = addOrSubtractDays(pDate, getTotalDays(pDuration, pIsCreated));

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getEndDateByDuration : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	public static int getTotalDays(Duration pDuration, boolean isCreated) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getTotalDays : pDuration : " + pDuration + ", isCreated : " + isCreated);

		int lTotalDays = 0;
		if (pDuration.getUnit().equalsIgnoreCase(DurationUnits.DAY.toString()) || pDuration.getUnit().equalsIgnoreCase(DurationUnits.DAILY.toString())) {
			if (isCreated)
				lTotalDays = pDuration.getValue() + 1;
			else
				lTotalDays = pDuration.getValue();
		} else if (pDuration.getUnit().equalsIgnoreCase(DurationUnits.WEEK.toString()) || pDuration.getUnit().equalsIgnoreCase(DurationUnits.WEEKLY.toString())) {
			if (isCreated)
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_WEEK) + 1;
			else
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_WEEK);
		} else if (pDuration.getUnit().equalsIgnoreCase(DurationUnits.MONTH.toString()) || pDuration.getUnit().equalsIgnoreCase(DurationUnits.MONTHLY.toString())) {
			if (isCreated)
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_MONTH) + 1;
			else
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_MONTH);
		} else if (pDuration.getUnit().equalsIgnoreCase(DurationUnits.YEAR.toString()) || pDuration.getUnit().equalsIgnoreCase(DurationUnits.YEARLY.toString())) {
			if (isCreated)
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_YEAR) + 1;
			else
				lTotalDays = (pDuration.getValue() * NO_OF_DAY_IN_YEAR);
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getTotalDays : lTotalDays : " + lTotalDays);
		
		return lTotalDays;
	}

	/**
	 * This method is used to add or subtract number of days in/from the provided
	 * date
	 * 
	 * @param pDate
	 * @param pDays
	 * @return {@code Date}
	 */
	public static Date addOrSubtractDays(Date pDate, int pDays) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in addOrSubtractDays : pDate : " + pDate + ", pDays : " + pDays);

		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.add(Calendar.DATE, pDays-1);
			calculatedDate = cal.getTime();
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving addOrSubtractDays : calculatedDate : " + calculatedDate);

		return calculatedDate;
	}

	public static long getDifferenceDays(Date d1, Date d2) {
		long diff = d2.getTime() - d1.getTime();
		return TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
	}

	public static Date addHoursToDate(Date pDate, int pHours) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in addHoursToDate : pDate : " + pDate + ", pHours : " + pHours);

		Calendar calendar = Calendar.getInstance();
		calendar.setTime(pDate);
		calendar.add(Calendar.HOUR_OF_DAY, pHours);
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving addHoursToDate : calendar.getTime() : " + calendar.getTime());

		return calendar.getTime();
	}

	public static String getFinancialYearWithDate() {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getFinancialYear");

		StringBuilder lFinancialYear = new StringBuilder();
		int lYear = Calendar.getInstance().get(Calendar.YEAR);
		int lMonth = Calendar.getInstance().get(Calendar.MONTH) + 1;
		if (lMonth < 4) {
			lFinancialYear.append((lYear - 1)).append(LiteralConstants.APRIL_1ST).append("#").append(lYear).append("03-31");
		} else {
			lFinancialYear.append(lYear).append(LiteralConstants.APRIL_1ST).append("#").append((lYear + 1)).append("03-31");
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving in getFinancialYear : " + lFinancialYear.toString());

		return lFinancialYear.toString();
	}

	public static String getFinancialYearWithoutDate() {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getFinancialYearWithoutDate");

		StringBuilder lFinancialYear = new StringBuilder();
		int lYear = Calendar.getInstance().get(Calendar.YEAR);
		int lMonth = Calendar.getInstance().get(Calendar.MONTH) + 1;
		if (lMonth < 4) {
			lFinancialYear.append((lYear - 1)).append("-").append(lYear);
		} else {
			lFinancialYear.append(lYear).append("-").append((lYear + 1));
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving in getFinancialYearWithoutDate : " + lFinancialYear.toString());

		return lFinancialYear.toString();
	}
	
	public static String getFinancialYearFromDateWithoutDate(Date pDate) {
		Calendar lCal = Calendar.getInstance();
		if(null != pDate) {
			lCal.setTime(pDate);
		}
		if (lCal.get(Calendar.MONTH) < Calendar.APRIL) {
			return String.valueOf(lCal.get(Calendar.YEAR) - 1) + "-" + String.valueOf(lCal.get(Calendar.YEAR));
		} else {
			return String.valueOf(lCal.get(Calendar.YEAR)) + "-" + String.valueOf(lCal.get(Calendar.YEAR) + 1);
		}
	}
	
	public static String getFinancialYearFromDateWithDate(Date pDate) {
		StringBuilder lFinancialYear = new StringBuilder();
		Calendar lCal = Calendar.getInstance();
		if(null != pDate) {
			lCal.setTime(pDate);
		}
		if (lCal.get(Calendar.MONTH) < Calendar.APRIL) {
			lFinancialYear.append(lCal.get(Calendar.YEAR) - 1).append(LiteralConstants.APRIL_1ST).append("#").append(lCal.get(Calendar.YEAR)).append("-03-31");
		} else {
			lFinancialYear.append(lCal.get(Calendar.YEAR)).append(LiteralConstants.APRIL_1ST).append("#").append(lCal.get(Calendar.YEAR) + 1).append("-03-31");
		}
		return lFinancialYear.toString();
	}
	
	public static String[] getQuaterFromDate(Object pDate) {
		int lQuater = 0;
		if (pDate instanceof Date) {
			LocalDate lDate = ((Date) pDate).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
			lQuater = lDate.get(IsoFields.QUARTER_OF_YEAR);
		} else if (pDate instanceof LocalDate) {
			lQuater = ((LocalDate) pDate).get(IsoFields.QUARTER_OF_YEAR);
		}

		switch (lQuater) {
		case 1:
			return new String[] { "1", "3" };
		case 2:
			return new String[] { "4", "6" };
		case 3:
			return new String[] { "7", "9" };
		case 4:
			return new String[] { "10", "12" };
		default:
			//Do Nothing
		}
		return new String[] {};
	}
	
	public static String getTimeFromDate(Date pDate) {
		String lTime = null;
		if (pDate!= null) {
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat ("hh:mm aa");
			lTime = simpleDateFormat.format(pDate);
		} 
		return lTime;
	}
	
	public static boolean isValidDate(String input) {
		DateTimeFormatter dateFormatter = DateTimeFormatter.BASIC_ISO_DATE;
		try {
			LocalDate.parse(input, dateFormatter);
		} catch(DateTimeParseException e) {
			return false;
		}
		return true;
	}
	
	public static boolean isValidDate(Date input) {
		Calendar lCal = Calendar.getInstance();
		lCal.setTime(input);
		String lYear = String.valueOf(lCal.get(Calendar.YEAR));
		return lYear.length() == 4;
	}

	public static boolean isValidDate(String pInput, String pFormat) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(pFormat);
        try {
            LocalDate.parse(pInput, dateFormatter);
        } catch(DateTimeParseException e) {
            return false;
        }
        return true;
    }
	public static void main(String... strings) {
		Date pDate = new Date();
		System.out.println(getWeekStartDate(pDate));
		System.out.println(getWeekEndDate(pDate));
		System.out.println(getMonthStartDate(pDate));
		System.out.println(getMonthEndDate(pDate));
		System.out.println(getYearStartDate(pDate));
		System.out.println(getYearEndDate(pDate));
		System.out.println(getEndDateByUnit(pDate, "Month"));
		System.out.println(getEndDateByDuration(pDate, new Duration("month", 2), true));
	}
	
}
