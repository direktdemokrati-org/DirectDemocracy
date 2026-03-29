<#include "/layouts/default.ftl" />
<#macro mainContent>
	<section class="bg-white shadow rounded-lg p-6 mb-8">
        <h1 class="text-2xl font-semibold mb-2">Så hanterar vi dina personuppgifter</h1>
        <p class="mb-4">
            Vi samlar in vissa personuppgifter för att kunna leverera funktionalitet till våra användare.
        </p>
        <h2 class="text-xl font-semibold mb-4">Vilka uppgifter samlas in och hur?</h2>
        <p class="mb-4">
            Endast personuppgifter för registrerade användare lagras, vilket innefattar:
        </p>
        <ul class="list-disc list-inside mb-4">
            <li>
                E-postadress (nödvändig för registrering)
            </li>
            <li>
                Mobiltelefonnummer i hashat format (nödvändig för verifiering av konto)
            </li>
            <li>
                Valfria profiluppgifter: Födelseår, kön och region
            </li>
        </ul>
        <p class="mb-4">
            Dessa uppgifter lämnas av användaren.
        </p>
        <p class="mb-4">
            Vid röstning på betänkanden associeras inte din röst med ditt konto, endast att du har röstat. <!--Läs mer under vår <a href="/integritetspolicy">integritetspolicy</a>.-->
            När voteringen sker i riksdagen tar vi bort anknytningen mellan ditt konto och att du röstat.
        </p>

        <h2 class="text-xl font-semibold mb-4">I vilka syften samlas uppgifter in?</h2>
		<p class="mb-4">
			Vi samlar in personuppgifter i följande syften: 
            <ul class="list-disc list-inside mb-4">
                <li>Verifiera användare så att inte samma individ ska kunna rösta flera gånger</li>
                <li>Generera anonym statistik</li>
            </ul>
        </p>

        <h2 class="text-xl font-semibold mb-4">Hur länge lagrar vi dina uppgifter?</h2>
        <p class="mb-4">
            De valfria profiluppgifterna lagras så länge användaren har sitt medtycke, det vill säga så länge användaren har ett konto och har de valfria uppgifterna angivna i sin <a href="/profil">profil</a>. Användaren kan när som helst ta bort de valfria uppgifterna från sin profil, varvid de försvinner helt från våra system. Om användaren väljer att ta bort sitt konto raderas också alla associerade uppgifter, inklusive röster på betänkanden (dock inte vad användaren röstat på eftersom det är anonymt). Om användaren är inaktiv under en längre period kan kontot komma att tas bort av oss, och även då raderas alla associerade uppgifter.<br>
        </p>
        <p class="mb-4">
            Personuppgifter som aggregerats till statistik tas inte bort eftersom de tappat associationen till den enskilda användaren.
        </p>
        <h2 class="text-xl font-semibold mb-4">Till vilka lämnar vi ut dina uppgifter?</h2>
        <p class="mb-4">
            Vi lämnar inte ut personuppgifter till andra.
        </p>
        <h2 class="text-xl font-semibold mb-4">Hur begär jag ut min data?</h2>
        <p class="mb-4">
            Informationen som lagras är samma som du själv kan se på din <a href="/profil">profil</a>. Du kan i enlighet med dataskyddsförordningen också begära ut informationen associerad till din användare, kontakta i så fall <a href="mailto:info@direktdemokrati.org">info@direktdemokrati.org</a> med samma e-postadress som du registrerat ditt konto med.
        </p>
        <p class="text-gray-700 mb-4"></p>
	</section>
</#macro>
