package com.verifyoffer.service;

import com.verifyoffer.engine.OfferForensicEngine;
import com.verifyoffer.entity.*;
import com.verifyoffer.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final VerifiedCompanyRepository companyRepository;
    private final ScamReportRepository scamReportRepository;
    private final GhostJobLogRepository ghostJobLogRepository;
    private final OfferScanRepository offerScanRepository;
    private final OfferForensicEngine forensicEngine;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        User student = seedUsers();
        seedVerifiedCompanies();
        seedScamReports(student);
        seedGhostJobLogs(student);
        seedSampleScans(student);
        log.info("VerifyOffer database seeding check complete.");
    }

    private User seedUsers() {
        User student = userRepository.findByEmailIgnoreCase("student@verifyoffer.com").orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName("Aarav Sharma")
                        .email("student@verifyoffer.com")
                        .passwordHash(passwordEncoder.encode("Student@123"))
                        .role(Role.STUDENT)
                        .trustScore(85)
                        .build())
        );

        userRepository.findByEmailIgnoreCase("reviewer@verifyoffer.com").orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName("Priya Nair")
                        .email("reviewer@verifyoffer.com")
                        .passwordHash(passwordEncoder.encode("Reviewer@123"))
                        .role(Role.VERIFIED_REVIEWER)
                        .trustScore(160)
                        .build())
        );

        userRepository.findByEmailIgnoreCase("admin@verifyoffer.com").orElseGet(() ->
                userRepository.save(User.builder()
                        .fullName("VerifyOffer Security Admin")
                        .email("admin@verifyoffer.com")
                        .passwordHash(passwordEncoder.encode("Admin@123"))
                        .role(Role.ADMIN)
                        .trustScore(500)
                        .build())
        );

        return student;
    }

    private void seedVerifiedCompanies() {
        if (companyRepository.count() >= 100) {
            return;
        }

        List<String[]> companies = List.of(
                new String[]{"Infosys Limited", "infosys.com", "L85110KA1981PLC013115", "IT Services"},
                new String[]{"Tata Consultancy Services", "tcs.com", "L22210MH1995PLC084781", "IT Services"},
                new String[]{"Wipro Limited", "wipro.com", "L32102KA1945PLC020800", "IT Services"},
                new String[]{"HCL Technologies", "hcltech.com", "L74140DL1991PLC046369", "IT Services"},
                new String[]{"Tech Mahindra", "techmahindra.com", "L64200MH1986PLC041370", "IT Services"},
                new String[]{"Cognizant", "cognizant.com", "US-NASD-CTSH", "IT Consulting"},
                new String[]{"Accenture", "accenture.com", "IE-NYSE-ACN", "Consulting"},
                new String[]{"Capgemini", "capgemini.com", "FR-EPA-CAP", "IT Consulting"},
                new String[]{"Google", "google.com", "US-NASD-GOOGL", "Big Tech"},
                new String[]{"Microsoft", "microsoft.com", "US-NASD-MSFT", "Big Tech"},
                new String[]{"Amazon", "amazon.com", "US-NASD-AMZN", "E-Commerce & Cloud"},
                new String[]{"Meta", "meta.com", "US-NASD-META", "Social & AI"},
                new String[]{"Apple", "apple.com", "US-NASD-AAPL", "Consumer Tech"},
                new String[]{"Netflix", "netflix.com", "US-NASD-NFLX", "Entertainment Tech"},
                new String[]{"Adobe", "adobe.com", "US-NASD-ADBE", "Enterprise Software"},
                new String[]{"Salesforce", "salesforce.com", "US-NYSE-CRM", "Cloud SaaS"},
                new String[]{"Oracle", "oracle.com", "US-NYSE-ORCL", "Enterprise Cloud"},
                new String[]{"IBM", "ibm.com", "US-NYSE-IBM", "Enterprise Tech"},
                new String[]{"Cisco", "cisco.com", "US-NASD-CSCO", "Networking"},
                new String[]{"Intel", "intel.com", "US-NASD-INTC", "Semiconductors"},
                new String[]{"NVIDIA", "nvidia.com", "US-NASD-NVDA", "AI & Semiconductors"},
                new String[]{"AMD", "amd.com", "US-NASD-AMD", "Semiconductors"},
                new String[]{"Qualcomm", "qualcomm.com", "US-NASD-QCOM", "Semiconductors"},
                new String[]{"SAP", "sap.com", "DE-ETR-SAP", "Enterprise ERP"},
                new String[]{"ServiceNow", "servicenow.com", "US-NYSE-NOW", "Cloud SaaS"},
                new String[]{"Atlassian", "atlassian.com", "US-NASD-TEAM", "Developer Tools"},
                new String[]{"Zoho Corporation", "zoho.com", "U72900TN2010PTC074527", "Cloud SaaS"},
                new String[]{"Freshworks", "freshworks.com", "US-NASD-FRSH", "Cloud SaaS"},
                new String[]{"Flipkart", "flipkart.com", "U51909KA2011PTC061507", "E-Commerce"},
                new String[]{"Razorpay", "razorpay.com", "U72200KA2013PTC097389", "Fintech"},
                new String[]{"PhonePe", "phonepe.com", "U67190KA2012PTC176107", "Fintech"},
                new String[]{"Paytm", "paytm.com", "L72200DL2000PLC108985", "Fintech"},
                new String[]{"CRED", "cred.club", "U74999KA2018PTC111988", "Fintech"},
                new String[]{"Zerodha", "zerodha.com", "U67190KA2015PTC079803", "Fintech"},
                new String[]{"Groww", "groww.in", "U65100KA2018PTC116414", "Fintech"},
                new String[]{"Swiggy", "swiggy.com", "U74110KA2013PLC096530", "Consumer Tech"},
                new String[]{"Zomato", "zomato.com", "L93030DL2010PLC198141", "Consumer Tech"},
                new String[]{"Meesho", "meesho.com", "U74999KA2015PTC082263", "E-Commerce"},
                new String[]{"Nykaa", "nykaa.com", "L52600MH2012PLC230136", "E-Commerce"},
                new String[]{"Postman", "postman.com", "US-SF-POSTMAN", "Developer Tools"},
                new String[]{"BrowserStack", "browserstack.com", "U72900MH2011PTC219707", "Developer Tools"},
                new String[]{"Swiggy Instamart", "swiggy.in", "U74110KA2013PLC096530", "Consumer Tech"},
                new String[]{"Ola", "olacabs.com", "U72900KA2010PTC056091", "Mobility"},
                new String[]{"Uber", "uber.com", "US-NYSE-UBER", "Mobility"},
                new String[]{"Airbnb", "airbnb.com", "US-NASD-ABNB", "Travel Tech"},
                new String[]{"Stripe", "stripe.com", "US-SF-STRIPE", "Fintech"},
                new String[]{"Shopify", "shopify.com", "CA-NYSE-SHOP", "E-Commerce SaaS"},
                new String[]{"Datadog", "datadoghq.com", "US-NASD-DDOG", "Observability"},
                new String[]{"Snowflake", "snowflake.com", "US-NYSE-SNOW", "Data Cloud"},
                new String[]{"Databricks", "databricks.com", "US-SF-DBX", "Data & AI"},
                new String[]{"Palantir", "palantir.com", "US-NYSE-PLTR", "Data Analytics"},
                new String[]{"Cloudflare", "cloudflare.com", "US-NYSE-NET", "Cybersecurity"},
                new String[]{"CrowdStrike", "crowdstrike.com", "US-NASD-CRWD", "Cybersecurity"},
                new String[]{"Palo Alto Networks", "paloaltonetworks.com", "US-NASD-PANW", "Cybersecurity"},
                new String[]{"Zscaler", "zscaler.com", "US-NASD-ZS", "Cybersecurity"},
                new String[]{"Deloitte", "deloitte.com", "UK-GLOBAL-DEL", "Consulting"},
                new String[]{"PwC", "pwc.com", "UK-GLOBAL-PWC", "Consulting"},
                new String[]{"EY", "ey.com", "UK-GLOBAL-EY", "Consulting"},
                new String[]{"KPMG", "kpmg.com", "NL-GLOBAL-KPMG", "Consulting"},
                new String[]{"McKinsey & Company", "mckinsey.com", "US-NY-MCK", "Strategy Consulting"},
                new String[]{"Boston Consulting Group", "bcg.com", "US-BOS-BCG", "Strategy Consulting"},
                new String[]{"Bain & Company", "bain.com", "US-BOS-BAIN", "Strategy Consulting"},
                new String[]{"Goldman Sachs", "gs.com", "US-NYSE-GS", "Investment Banking"},
                new String[]{"JPMorgan Chase", "jpmorgan.com", "US-NYSE-JPM", "Banking & Tech"},
                new String[]{"Morgan Stanley", "morganstanley.com", "US-NYSE-MS", "Banking & Tech"},
                new String[]{"Barclays", "barclays.com", "UK-LON-BARC", "Banking & Tech"},
                new String[]{"American Express", "americanexpress.com", "US-NYSE-AXP", "Fintech & Banking"},
                new String[]{"Visa", "visa.com", "US-NYSE-V", "Payments"},
                new String[]{"Mastercard", "mastercard.com", "US-NYSE-MA", "Payments"},
                new String[]{"PayPal", "paypal.com", "US-NASD-PYPL", "Payments"},
                new String[]{"Intuit", "intuit.com", "US-NASD-INTU", "Fintech SaaS"},
                new String[]{"LinkedIn", "linkedin.com", "US-MSFT-LNKD", "Professional Network"},
                new String[]{"GitHub", "github.com", "US-MSFT-GH", "Developer Platform"},
                new String[]{"GitLab", "gitlab.com", "US-NASD-GTLB", "DevSecOps"},
                new String[]{"HashiCorp", "hashicorp.com", "US-IBM-HCP", "Cloud Infrastructure"},
                new String[]{"MongoDB", "mongodb.com", "US-NASD-MDB", "Database Cloud"},
                new String[]{"Elastic", "elastic.co", "US-NYSE-ESTC", "Search & Observability"},
                new String[]{"Confluent", "confluent.io", "US-NASD-CFLT", "Streaming Data"},
                new String[]{"Twilio", "twilio.com", "US-NYSE-TWLO", "Cloud Comms"},
                new String[]{"Zoom", "zoom.us", "US-NASD-ZM", "Collaboration"},
                new String[]{"Slack", "slack.com", "US-CRM-SLK", "Collaboration"},
                new String[]{"Notion", "notion.so", "US-SF-NOTION", "Productivity SaaS"},
                new String[]{"Figma", "figma.com", "US-SF-FIGMA", "Design SaaS"},
                new String[]{"Canva", "canva.com", "AU-SYD-CANVA", "Design SaaS"},
                new String[]{"Spotify", "spotify.com", "SE-NYSE-SPOT", "Streaming Tech"},
                new String[]{"LTIMindtree", "ltimindtree.com", "L72900MH1996PLC104693", "IT Services"},
                new String[]{"Mphasis", "mphasis.com", "L30007KA1992PLC025294", "IT Services"},
                new String[]{"Persistent Systems", "persistent.com", "L72300PN1990PLC056696", "IT Services"},
                new String[]{"Coforge", "coforge.com", "L72100DL1992PLC048753", "IT Services"},
                new String[]{"Larsen & Toubro Infotech", "lntinfotech.com", "L72900MH1996PLC104693", "Engineering & IT"},
                new String[]{"Reliance Jio", "jio.com", "U72900MH2007PLC234712", "Telecom & Digital"},
                new String[]{"Bharti Airtel", "airtel.in", "L74899HR1995PLC095967", "Telecom & Digital"},
                new String[]{"Tata Elxsi", "tataelxsi.com", "L85110KA1989PLC009968", "Design & Tech"},
                new String[]{"Zensar Technologies", "zensar.com", "L72200PN1963PLC012621", "IT Services"},
                new String[]{"Birlasoft", "birlasoft.com", "L72200PN1990PLC059594", "IT Services"},
                new String[]{"Cyient", "cyient.com", "L72200TG1991PLC013134", "Engineering Tech"},
                new String[]{"Thoughtworks", "thoughtworks.com", "US-NASD-TWKS", "Software Consulting"},
                new String[]{"EPAM Systems", "epam.com", "US-NYSE-EPAM", "Software Engineering"},
                new String[]{"Publicis Sapient", "publicissapient.com", "FR-PUB-SAP", "Digital Consulting"},
                new String[]{"MakeMyTrip", "makemytrip.com", "MU-NASD-MMYT", "Travel Tech"},
                new String[]{"Dream11", "dream11.com", "U74999MH2007PTC170452", "Consumer Tech"},
                new String[]{"Pine Labs", "pinelabs.com", "U72900DL1998PLC093593", "Fintech"},
                new String[]{"Acko", "acko.com", "U74110KA2016PTC128176", "Insurtech"},
                new String[]{"Urban Company", "urbancompany.com", "U74140DL2014PTC274413", "Consumer Tech"}
        );

        for (String[] row : companies) {
            if (companyRepository.findByOfficialDomainIgnoreCase(row[1]).isEmpty()) {
                companyRepository.save(VerifiedCompany.builder()
                        .companyName(row[0])
                        .officialDomain(row[1])
                        .cinNumber(row[2])
                        .industry(row[3])
                        .isVerified(true)
                        .communityFlagged(false)
                        .ghostJobRate(0.0)
                        .build());
            }
        }
    }

    private void seedScamReports(User student) {
        if (scamReportRepository.count() >= 15) {
            return;
        }

        record SeedScam(String domain, String contact, ScamType type, String desc, int upvotes, int reports, ReportStatus status) {}

        List<SeedScam> scams = List.of(
                new SeedScam("infosys-careers-india.com", "hr@infosys-careers-india.com | UPI: infosys.onboarding@ybl", ScamType.FEE_SCAM,
                        "Sent fake Infosys System Engineer offer letter demanding ₹14,500 refundable laptop security deposit within 2 hours via UPI.", 142, 19, ReportStatus.VERIFIED_SCAM),
                new SeedScam("tcs-hiring.in", "recruitment@tcs-hiring.in | +91-98104-XXXXX", ScamType.IMPERSONATION,
                        "Typosquatted TCS portal collecting ₹3,500 registration & document verification fees from B.Tech freshers after fake telephonic round.", 118, 15, ReportStatus.VERIFIED_SCAM),
                new SeedScam("wipro-onboarding-desk.com", "hr.desk@wipro-onboarding-desk.com", ScamType.FEE_SCAM,
                        "Demands ₹8,999 Java training module fee promising guaranteed Wipro WILP joining letter within 48 hours.", 94, 11, ReportStatus.VERIFIED_SCAM),
                new SeedScam("amazon-wfh-careers.in", "jobs@amazon-wfh-careers.in | Telegram @amz_hr_ind", ScamType.FEE_SCAM,
                        "Promises ₹45,000/month remote catalog data-entry role with zero interview; asks ₹2,499 portal activation charge.", 165, 24, ReportStatus.VERIFIED_SCAM),
                new SeedScam("accenture-india-jobs.co", "talent@accenture-india-jobs.co", ScamType.IMPERSONATION,
                        "Clone of Accenture careers page harvesting Aadhaar, PAN scans, and ₹4,200 background verification fee.", 87, 9, ReportStatus.VERIFIED_SCAM),
                new SeedScam("gmail.com", "hr.deloitte.campus2026@gmail.com", ScamType.IMPERSONATION,
                        "Recruiter using free Gmail ID impersonating Deloitte campus placement team; asks candidates to pay ₹5,000 for assessment link.", 76, 8, ReportStatus.VERIFIED_SCAM),
                new SeedScam("razorpay-internships.online", "intern@razorpay-internships.online", ScamType.DATA_HARVESTING,
                        "Fake ₹60,000/month backend internship form collecting bank account numbers, IFSC codes, and Aadhaar PDFs.", 63, 7, ReportStatus.VERIFIED_SCAM),
                new SeedScam("zoho-recruit-portal.in", "offer@zoho-recruit-portal.in", ScamType.FEE_SCAM,
                        "Issues PDF offer with forged Zoho letterhead demanding ₹6,000 refundable training bond before orientation.", 58, 6, ReportStatus.VERIFIED_SCAM),
                new SeedScam("flipkart-hub-jobs.com", "supplychain@flipkart-hub-jobs.com | UPI: fk.verify@okicici", ScamType.FEE_SCAM,
                        "Demands ₹1,999 ID card & uniform charge for warehouse analyst role with immediate joining claim.", 71, 10, ReportStatus.VERIFIED_SCAM),
                new SeedScam("google-step-india.org", "campus@google-step-india.org", ScamType.IMPERSONATION,
                        "Fraudulent Google STEP internship invite asking students to buy a mandatory ₹7,500 certification voucher.", 110, 14, ReportStatus.VERIFIED_SCAM),
                new SeedScam("cognizant-offer-verify.in", "verify@cognizant-offer-verify.in", ScamType.DATA_HARVESTING,
                        "Phishing portal mimicking Cognizant GenC onboarding to steal university credentials and PAN details.", 49, 5, ReportStatus.VERIFIED_SCAM),
                new SeedScam("hcl-tech-careers.co.in", "hr@hcl-tech-careers.co.in", ScamType.FEE_SCAM,
                        "Asks freshers to deposit ₹12,000 for MacBook dispatch prior to virtual onboarding.", 67, 8, ReportStatus.VERIFIED_SCAM),
                new SeedScam("techmahindra-hrdesk.in", "desk@techmahindra-hrdesk.in", ScamType.IMPERSONATION,
                        "Uses WhatsApp Business with forged Tech Mahindra logo demanding ₹3,000 medical & BGV fee.", 42, 4, ReportStatus.VERIFIED_SCAM),
                new SeedScam("novabyte-solutions.xyz", "careers@novabyte-solutions.xyz", ScamType.GHOST_JOB,
                        "Reposts identical Java Intern listing every 14 days for 6 months to harvest resumes and sell coding bootcamp leads.", 33, 4, ReportStatus.PENDING),
                new SeedScam("apexcloud-hiring.site", "hr@apexcloud-hiring.site", ScamType.FEE_SCAM,
                        "Offers ₹24 LPA WFH fresher package with no technical interview; requires ₹9,500 software license deposit.", 29, 3, ReportStatus.PENDING)
        );

        for (SeedScam s : scams) {
            String hash = forensicEngine.computeSha256(s.domain + "|" + s.contact + "|" + s.desc);
            if (scamReportRepository.findByEvidenceHash(hash).isEmpty()) {
                scamReportRepository.save(ScamReport.builder()
                        .userId(student.getId())
                        .targetDomain(s.domain)
                        .recruiterContact(s.contact)
                        .scamType(s.type)
                        .description(s.desc)
                        .evidenceHash(hash)
                        .upvotes(s.upvotes)
                        .reportCount(s.reports)
                        .status(s.status)
                        .build());
            }
        }
    }

    private void seedGhostJobLogs(User student) {
        if (ghostJobLogRepository.count() >= 25) {
            return;
        }

        record SeedGhost(String company, String title, String portal, int daysOpen, boolean gotResponse) {}

        List<SeedGhost> logs = List.of(
                new SeedGhost("Infosys Limited", "Systems Engineer", "Naukri", 120, false),
                new SeedGhost("Infosys Limited", "Java Developer Intern", "LinkedIn", 95, false),
                new SeedGhost("Infosys Limited", "Digital Specialist Engineer", "LinkedIn", 22, true),
                new SeedGhost("Infosys Limited", "Backend Engineer", "Naukri", 108, false),
                new SeedGhost("Tata Consultancy Services", "Ninja Software Engineer", "Naukri", 18, true),
                new SeedGhost("Tata Consultancy Services", "Cloud Support Analyst", "LinkedIn", 92, false),
                new SeedGhost("Tata Consultancy Services", "React Developer", "Indeed", 14, true),
                new SeedGhost("Accenture", "Associate Software Engineer", "LinkedIn", 115, false),
                new SeedGhost("Accenture", "Application Dev Analyst", "Naukri", 130, false),
                new SeedGhost("Accenture", "Full Stack Intern", "LinkedIn", 98, false),
                new SeedGhost("Accenture", "Cloud Engineering Associate", "LinkedIn", 25, true),
                new SeedGhost("Wipro Limited", "Project Engineer", "Naukri", 104, false),
                new SeedGhost("Wipro Limited", "QA Automation Intern", "Internshala", 96, false),
                new SeedGhost("Wipro Limited", "Java Spring Boot Dev", "LinkedIn", 19, true),
                new SeedGhost("Cognizant", "GenC Next Developer", "LinkedIn", 140, false),
                new SeedGhost("Cognizant", "Programmer Analyst", "Naukri", 112, false),
                new SeedGhost("Cognizant", "Data Analyst", "Indeed", 88, false),
                new SeedGhost("Zoho Corporation", "Software Developer", "LinkedIn", 16, true),
                new SeedGhost("Zoho Corporation", "Web Developer Intern", "Unstop", 12, true),
                new SeedGhost("Zoho Corporation", "QA Engineer", "LinkedIn", 45, false),
                new SeedGhost("Razorpay", "SDE-1 Backend", "LinkedIn", 21, true),
                new SeedGhost("Razorpay", "Frontend Intern", "Wellfound", 11, true),
                new SeedGhost("Razorpay", "Platform Engineer", "LinkedIn", 94, false),
                new SeedGhost("Flipkart", "SDE Intern", "Unstop", 15, true),
                new SeedGhost("Flipkart", "Data Science Intern", "LinkedIn", 102, false),
                new SeedGhost("Flipkart", "Product Analyst", "LinkedIn", 67, false),
                new SeedGhost("Amazon", "SDE-1 University Grad", "LinkedIn", 28, true),
                new SeedGhost("Amazon", "Cloud Support Associate", "Naukri", 118, false),
                new SeedGhost("Amazon", "ML Data Associate", "Indeed", 95, false),
                new SeedGhost("CRED", "Backend Engineer Intern", "Wellfound", 14, true),
                new SeedGhost("CRED", "iOS Developer", "LinkedIn", 20, true)
        );

        for (SeedGhost g : logs) {
            ghostJobLogRepository.save(GhostJobLog.builder()
                    .companyName(g.company)
                    .jobTitle(g.title)
                    .jobPortal(g.portal)
                    .daysOpen(g.daysOpen)
                    .gotResponse(g.gotResponse)
                    .userId(student.getId())
                    .build());
        }
    }

    private void seedSampleScans(User student) {
        if (offerScanRepository.count() > 0) {
            return;
        }

        String scamText = """
                CONGRATULATIONS! You are selected for Software Engineer (WFH) at Infosys India.
                Package: ₹24 LPA Work From Home, no technical interview required.
                To dispatch your corporate laptop, please pay a refundable security deposit of ₹15,000 within 2 hours via UPI to infosys.onboarding@ybl.
                Offer expires tonight! Contact HR on WhatsApp only.
                """;
        OfferForensicEngine.ForensicReport scamReport = forensicEngine.analyze(
                "Infosys", "hr@infosys-careers-india.com", "https://infosys-careers-india.com/offer", scamText);

        offerScanRepository.save(OfferScan.builder()
                .userId(student.getId())
                .companyNameInput("Infosys")
                .recruiterEmail("hr@infosys-careers-india.com")
                .jobUrl("https://infosys-careers-india.com/offer")
                .offerTextHash(scamReport.getOfferTextHash())
                .extractedText(scamReport.getExtractedText())
                .authenticityScore(scamReport.getAuthenticityScore())
                .verdict(scamReport.getVerdict())
                .dnsValid(scamReport.getDnsDetails().isDnsValid())
                .mxValid(scamReport.getDnsDetails().isMxValid())
                .lookalikeTarget(scamReport.getDnsDetails().getLookalikeTarget())
                .findingsJson(scamReport.getFindingsJson())
                .build());

        String legitText = """
                Zoho Corporation Pvt. Ltd. (CIN: U72900TN2010PTC074527)
                Registered Office: Estancia IT Park, Plot No. 140 & 151, GST Road, Chennai.
                We are pleased to offer you the position of Member Technical Staff.
                Your onboarding is subject to standard background verification. Reporting manager details will be shared on the official portal.
                Zoho Corporation is an equal opportunity employer and never asks for money or any fee during recruitment.
                Includes EPF, gratuity, and standard probation period of 6 months.
                """;
        OfferForensicEngine.ForensicReport legitReport = forensicEngine.analyze(
                "Zoho Corporation", "careers@zoho.com", "https://zoho.com/careers", legitText);

        offerScanRepository.save(OfferScan.builder()
                .userId(student.getId())
                .companyNameInput("Zoho Corporation")
                .recruiterEmail("careers@zoho.com")
                .jobUrl("https://zoho.com/careers")
                .offerTextHash(legitReport.getOfferTextHash())
                .extractedText(legitReport.getExtractedText())
                .authenticityScore(legitReport.getAuthenticityScore())
                .verdict(legitReport.getVerdict())
                .dnsValid(legitReport.getDnsDetails().isDnsValid())
                .mxValid(legitReport.getDnsDetails().isMxValid())
                .lookalikeTarget(legitReport.getDnsDetails().getLookalikeTarget())
                .findingsJson(legitReport.getFindingsJson())
                .build());
    }
}
