import { createContext, useContext, useEffect, useState } from 'react';

const STORAGE_KEY = 'betnet_lang';

const TRANSLATIONS = {
  en: {
    brandSubtitle: 'Real Estate Marketplace',
    navHome: 'Home',
    navProperties: 'Properties',
    navForSellers: 'For Sellers',
    navForBuyers: 'For Buyers',
    navAbout: 'About',
    navContact: 'Contact',
    navDashboard: 'Dashboard',
    navSellerStudio: 'Seller Studio',
    navInspector: 'Inspector',
    navAdmin: 'Admin',
    signIn: 'Sign in',
    register: 'Register',
    notifications: 'Notifications',
    signOut: 'Sign Out',
    heroBadge: 'Verified Sellers & Inspected Listings',
    heroTitle: 'Find Verified Real Estate Across Ethiopia',
    heroSubtitle: 'Browse verified homes, apartments, commercial buildings, and land with transparent verification and structured agreements.',
    searchKeywordPlaceholder: 'Search neighborhood, title, or keyword...',
    searchCityPlaceholder: 'City (e.g. Addis Ababa)',
    forSale: 'For Sale',
    searchBtn: 'Search',
    resetFiltersBtn: 'Reset Filters',
    exploreByCity: 'Explore by City',
    exploreByCitySub: 'Discover verified properties in major Ethiopian hubs',
    viewAllListings: 'View All Listings',
    browseByType: 'Browse by Property Type',
    latestListings: 'Latest Verified Listings',
    browseMarketplace: 'Browse Marketplace',
    sellerCtaTitle: 'List Your Property With Confidence',
    sellerCtaBody: 'Verify your seller profile, submit property documentation, and connect directly with verified buyers across Ethiopia.',
    becomeVerifiedSeller: 'Become a Verified Seller',
    marketplaceTitle: 'Property Marketplace',
    verifiedListingsMatch: 'verified listings matching your search',
    noPropertiesFound: 'No properties found',
    noPropertiesHint: 'Try broadening your location, price range, or property filters.',
    signInTitle: 'Sign In to Bet Net',
    signInSub: 'Access your buyer, seller, inspector, or admin workspace.',
    createAccountTitle: 'Create Bet Net Account',
    createAccountSub: 'Buyers browse and contact sellers for free. Sellers can verify and list properties.',
    fullNameLabel: 'Full Name',
    emailLabel: 'Email Address',
    phoneLabel: 'Ethiopian Mobile Number (optional)',
    passwordLabel: 'Password',
    confirmPasswordLabel: 'Confirm Password',
    createAccountBtn: 'Create Account',
    footerMarketplace: 'Marketplace',
    footerCompany: 'Company',
    footerLegal: 'Legal',
    footerBrowse: 'Browse Properties',
    footerPlans: 'Seller Plans',
    footerHowItWorks: 'How It Works',
    footerAbout: 'About Bet Net',
    footerFaq: 'FAQ',
    footerContact: 'Contact',
    footerTerms: 'Terms of Service',
    footerPrivacy: 'Privacy Policy',
  },
  am: {
    brandSubtitle: 'የሪል እስቴት ገበያ',
    navHome: 'መነሻ',
    navProperties: 'ንብረቶች',
    navForSellers: 'ለሻጮች',
    navForBuyers: 'ለገዢዎች',
    navAbout: 'ስለ እኛ',
    navContact: 'ያግኙን',
    navDashboard: 'ዳሽቦርድ',
    navSellerStudio: 'የሻጭ ክፍል',
    navInspector: 'ተቆጣጣሪ',
    navAdmin: 'አስተዳዳሪ',
    signIn: 'ግባ',
    register: 'ተመዝገብ',
    notifications: 'ማሳወቂያዎች',
    signOut: 'ውጣ',
    heroBadge: 'የተረጋገጡ ሻጮች እና ንብረቶች',
    heroTitle: 'በመላው ኢትዮጵያ የተረጋገጡ ንብረቶችን ያግኙ',
    heroSubtitle: 'የተረጋገጡ ቤቶችን፣ አፓርታማዎችን፣ የንግድ ሕንፃዎችን እና መሬቶችን ያለ ሽያጭ ኮሚሽን ይመልከቱ።',
    searchKeywordPlaceholder: 'ሰፈር፣ ርዕስ ወይም ቁልፍ ቃል ይፈልጉ...',
    searchCityPlaceholder: 'ከተማ (ለምሳሌ አዲስ አበባ)',
    forSale: 'ለሽያጭ',
    searchBtn: 'ፈልግ',
    resetFiltersBtn: 'ማጣሪያ አጽዳ',
    exploreByCity: 'በከተማ ይፈልጉ',
    exploreByCitySub: 'በዋና ዋና የኢትዮጵያ ከተሞች የተረጋገጡ ንብረቶችን ያግኙ',
    viewAllListings: 'ሁሉንም ይመልከቱ',
    browseByType: 'በንብረት ዓይነት ይፈልጉ',
    latestListings: 'አዳዲስ የተረጋገጡ ንብረቶች',
    browseMarketplace: 'ገበያውን ይጎብኙ',
    sellerCtaTitle: 'ንብረትዎን በእርግጠኝነት ያስተዋውቁ',
    sellerCtaBody: 'የሻጭ መገለጫዎን ያረጋግጡ፣ የንብረት ሰነዶችን ያስገቡ እና ከገዢዎች ጋር በቀጥታ ይገናኙ።',
    becomeVerifiedSeller: 'የተረጋገጠ ሻጭ ይሁኑ',
    marketplaceTitle: 'የንብረት ገበያ',
    verifiedListingsMatch: 'የተረጋገጡ ንብረቶች ተገኝተዋል',
    noPropertiesFound: 'ምንም ንብረት አልተገኘም',
    noPropertiesHint: 'የአካባቢ፣ የዋጋ ወይም የንብረት ማጣሪያዎችን አስፍተው ይሞክሩ።',
    signInTitle: 'ወደ Bet Net ይግቡ',
    signInSub: 'ወደ ገዢ፣ ሻጭ ወይም አስተዳዳሪ መለያዎ ይግቡ።',
    createAccountTitle: 'የ Bet Net መለያ ይፍጠሩ',
    createAccountSub: 'ገዢዎች በነጻ ይፈልጋሉ። ሻጮች መለያቸውን አረጋግጠው ንብረት መመዝገብ ይችላሉ።',
    fullNameLabel: 'ሙሉ ስም',
    emailLabel: 'ኢሜይል',
    phoneLabel: 'የኢትዮጵያ ስልክ ቁጥር (አማራጭ)',
    passwordLabel: 'የይለፍ ቃል',
    confirmPasswordLabel: 'የይለፍ ቃል ያረጋግጡ',
    createAccountBtn: 'መለያ ፍጠር',
    footerMarketplace: 'ገበያ',
    footerCompany: 'ድርጅት',
    footerLegal: 'ሕጋዊ',
    footerBrowse: 'ንብረቶችን ይመልከቱ',
    footerPlans: 'የሻጭ ዕቅዶች',
    footerHowItWorks: 'እንዴት ይሰራል',
    footerAbout: 'ስለ Bet Net',
    footerFaq: 'ተደጋጋሚ ጥያቄዎች',
    footerContact: 'ያግኙን',
    footerTerms: 'የአገልግሎት ውል',
    footerPrivacy: 'የግላዊነት ፖሊሲ',
  },
};

const LanguageContext = createContext({
  lang: 'en',
  setLang: () => {},
  t: (key) => TRANSLATIONS.en[key] || key,
});

export function LanguageProvider({ children }) {
  const [lang, setLang] = useState(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      return saved === 'am' ? 'am' : 'en';
    } catch {
      return 'en';
    }
  });

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, lang);
    } catch {}
    document.documentElement.lang = lang;
  }, [lang]);

  const t = (key) => TRANSLATIONS[lang]?.[key] || TRANSLATIONS.en[key] || key;

  return (
    <LanguageContext.Provider value={{ lang, setLang, t }}>
      {children}
    </LanguageContext.Provider>
  );
}

export function useLanguage() {
  return useContext(LanguageContext);
}
