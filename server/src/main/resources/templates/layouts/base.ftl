<!DOCTYPE html>
<html lang="${i18n.lang}">

<head>
	<meta charset="UTF-8">
	<meta name="viewport" content="width=device-width, initial-scale=1.0">
	<title>
		${pageTitle?default("Direktdemokrati")}
	</title>
	<link rel="icon" href="/favicon.ico" type="image/x-icon">
	<link rel="stylesheet" href="/app.css">
	<link rel="stylesheet" href="/style.css">
	<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Noto+Serif:wght@400;700&display=swap" rel="stylesheet">
	<#if head?exists>
		<@head/>
	</#if>
</head>

<body class="flex flex-col min-h-screen bg-gray-100">
	<header>
		<#include "/components/navbar.ftl" />
	</header>
	<#if layout?exists>
		<@layout/>
	</#if>
	<footer class="bg-white">
		<div class="mx-auto px-4 flex justify-between w-full max-w-screen-xl items-center">
			<div class="flex-1"></div>
			<div class="flex-1">
				<p class="text-center text-sm text-gray-500">
					${i18n.copyright}
				</p>
			</div>
			<div class="flex-1 text-right text-xs">
				<ul>
					<li class="mb-1"><a class="text-blue-600 hover:underline" href="/terms">${i18n.termsLabel}</a></li>
					<li class="mb-1"><a class="text-blue-600 hover:underline" href="/personuppgifter">${i18n.personalDataLabel}</a></li>
				</ul>
			</div>
		</div>
	</footer>
	<script src="/js/app.js"></script>
	<#if scripts?exists>
		<@scripts/>
	</#if>
</body>
</html>
