/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.content.info.item.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.product.constants.CPWebKeys;
import com.liferay.commerce.product.content.constants.CPContentWebKeys;
import com.liferay.commerce.product.content.helper.CPContentHelper;
import com.liferay.commerce.product.content.info.item.renderer.CPContentInfoItemRenderer;
import com.liferay.commerce.product.content.info.item.renderer.CPContentInfoItemRendererRegistry;
import com.liferay.commerce.product.helper.CPDefinitionHelper;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.product.type.simple.constants.SimpleCPTypeConstants;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.unsync.UnsyncStringWriter;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.PipingServletResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;


import org.frutilla.FrutillaRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Federico Toldo
 */
@RunWith(Arquillian.class)
public class SimpleCPContentInfoItemRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRenderCDNImage() throws Exception {
		frutillaRule.scenario(
			"Render the product card of a product"
		).given(
			"A product whose first image is a CDN image with a URL that " +
				"contains a double quote"
		).when(
			"The product card is rendered"
		).then(
			"The URL is escaped in the src attribute of the image"
		);

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		CommerceCatalog commerceCatalog = CommerceTestUtil.addCommerceCatalog(
			TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
			TestPropsValues.getUserId(), commerceCurrency.getCode());

		CPDefinition cpDefinition = CPTestUtil.addCPDefinitionFromCatalog(
			commerceCatalog.getGroupId(), SimpleCPTypeConstants.NAME, true,
			true);

		String cdnURL = StringBundler.concat(
			"http://", RandomTestUtil.randomString(), "/",
			RandomTestUtil.randomString(), ".png\"",
			RandomTestUtil.randomString(), "=\"",
			RandomTestUtil.randomString());

		CPTestUtil.addCDNCPAttachmentFileEntry(
			commerceCatalog.getGroupId(), TestPropsValues.getUserId(),
			cpDefinition.getCPDefinitionId(), cdnURL,
			RandomTestUtil.randomString());

		Group group = GroupTestUtil.addGroup();

		CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				group, layout);

		mockHttpServletRequest.setAttribute(
			CPContentWebKeys.CP_CONTENT_HELPER, _cpContentHelper);
		mockHttpServletRequest.setAttribute(
			CPWebKeys.CP_CATALOG_ENTRY,
			_cpDefinitionHelper.getCPCatalogEntry(
				0, group.getGroupId(), cpDefinition.getCPDefinitionId(),
				LocaleUtil.US, false));

		for (String name :
				new String[] {
					"showAddToCartButton", "showAddToWishListButton",
					"showAvailabilityLabel", "showCompareCheckbox",
					"showDiscontinuedLabel", "showName", "showPrice", "showSku"
				}) {

			mockHttpServletRequest.setAttribute(
				"liferay-commerce:product-card:" + name, Boolean.FALSE);
		}

		mockHttpServletRequest.setAttribute(
			"liferay-commerce:product-card:showImage", Boolean.TRUE);
		mockHttpServletRequest.setMethod(HttpMethods.GET);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setResponse(mockHttpServletResponse);

		UnsyncStringWriter unsyncStringWriter = new UnsyncStringWriter();

		CPContentInfoItemRenderer cpContentInfoItemRenderer =
			_cpContentInfoItemRendererRegistry.getCPContentInfoItemRenderer(
				SimpleCPTypeConstants.NAME);

		cpContentInfoItemRenderer.render(
			mockHttpServletRequest,
			new PipingServletResponse(
				mockHttpServletResponse, unsyncStringWriter));

		String content = unsyncStringWriter.toString();

		Assert.assertTrue(
			content,
			content.contains(
				"src=\"" + HtmlUtil.escapeAttribute(cdnURL) + "\""));
		Assert.assertFalse(content, content.contains(cdnURL));
	}

	@Rule
	public final FrutillaRule frutillaRule = new FrutillaRule();

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private CPContentHelper _cpContentHelper;

	@Inject
	private CPContentInfoItemRendererRegistry
		_cpContentInfoItemRendererRegistry;

	@Inject
	private CPDefinitionHelper _cpDefinitionHelper;

}