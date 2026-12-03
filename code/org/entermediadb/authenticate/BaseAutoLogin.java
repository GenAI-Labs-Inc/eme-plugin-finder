package org.entermediadb.authenticate;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openedit.ModuleManager;
import org.openedit.WebPageRequest;
import org.openedit.data.SearcherManager;
import org.openedit.users.User;
import org.openedit.users.UserManager;
import org.openedit.util.StringEncryption;

/**
 * Validates the two kinds of bearer credentials: 7 day key tokens (grant_type=key) and application
 * passwords. Both are rows in the system "userkey" table, so revoking a row (enabled=false) takes effect at once.
 */
public abstract class BaseAutoLogin implements AutoLoginProvider
{
	static final Log log = LogFactory.getLog(BaseAutoLogin.class);

	protected ModuleManager fieldModuleManager;
	protected StringEncryption fieldStringEncryption;

	public ModuleManager getModuleManager()
	{
		return fieldModuleManager;
	}

	public void setModuleManager(ModuleManager inModuleManager)
	{
		fieldModuleManager = inModuleManager;
	}

	protected SearcherManager getSearcherManager()
	{
		return (SearcherManager) getModuleManager().getBean("searcherManager");
	}

	protected UserManager getUserManager(WebPageRequest inReq)
	{
		String catalogid = inReq.findPathValue("catalogid");
		if (catalogid == null)
		{
			catalogid = "system";
		}
		return (UserManager) getModuleManager().getBean(catalogid, "userManager");
	}

	public StringEncryption getStringEncryption()
	{
		return fieldStringEncryption;
	}

	public void setStringEncryption(StringEncryption inStringEncryption)
	{
		fieldStringEncryption = inStringEncryption;
	}

	/**
	 * @return the user for a Bearer value (key token or application password), or null
	 */
	public User validateBearer(UserManager inUserManager, String inToken)
	{
		HttpServletResponse res = inReq.getResponse();
		if (res != null)
		{
			String name = getCookieEncryption().createMd5CookieName(inReq);
			try
			{
				String value = getCookieEncryption().getEnterMediaKey(inUser); /// TODO Change expiration to be 30 days
																				/// for keys?
				javax.servlet.http.Cookie cookie = new javax.servlet.http.Cookie(name, value);

				Data age = null;
				String catalogid = inReq.findPathValue("catalogid");
				if (catalogid != null)
				{
					age = getSearcherManager().getCachedData(catalogid, "catalogsettings", "cookie_expiration_age");
				}
				if (age == null)
				{
					age = getSearcherManager().getCachedData("system", "systemsettings", "cookie_expiration_age");
				}
				int maxage = 34560000; // 400 days Chrome standard
				if (age != null && age.get("value") != null && !age.get("value").isEmpty())
				{
					// how many seconds a given cookie should be
					maxage = Integer.parseInt(age.get("value"));
				}
				// A site can pin it in _site.xconf; path value only, never a request parameter.
				String pageage = inReq.findPathValue("cookie_expiration_age");
				if (pageage != null && !pageage.isEmpty())
				{
					maxage = Integer.parseInt(pageage);
				}
				cookie.setMaxAge(maxage);
				// Needs new servelet api jar
				// cookie.setHttpOnly(true);

				cookie.setPath("/"); // http://www.unix.org.ua/orelly/java-ent/servlet/ch07_04.htm This does not
										// really work. It tends to not send the data
				res.addCookie(cookie);
				inReq.putPageValue("entermediakey", value);
			}
			catch (Exception ex)
			{
				throw new OpenEditException(ex);
			}
			// TODO: Add a new alternative cookie that will auto login the user by passing
			// the md5 of a secret key + their password
			// TODO: If the MD5 matches on both sides then we are ok to log them in

		}
	}
}
