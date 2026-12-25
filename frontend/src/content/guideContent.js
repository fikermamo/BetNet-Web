export const SELLERS_PAGE_CONTENT = {
  hero: {
    badge: 'For Sellers',
    titleBefore: 'List Your Property with ',
    titleGold: 'Confidence',
    subtitle: 'Reach thousands of verified buyers across Ethiopia with Betnet.',
    ctaLabel: 'Register as Seller',
    image: '/images/guides/sellers-dusk-villa.jpg',
    imageAlt: 'Modern two-story house illuminated at dusk',
    checklist: ['Verified Buyers', 'Secure Transactions', 'Professional Support'],
  },
  whySell: {
    title: 'Why Sell with Betnet?',
    subtitle: 'Your trusted partner in real estate.',
    cards: [
      {
        icon: 'Home',
        title: 'Wide Audience',
        text: 'Reach more buyers across Ethiopia.',
      },
      {
        icon: 'ShieldCheck',
        title: 'Verified Platform',
        text: 'Safe and trustworthy marketplace.',
      },
      {
        icon: 'CloudUpload',
        title: 'Easy Listing',
        text: 'Post your property in minutes.',
      },
      {
        icon: 'Headphones',
        title: 'Dedicated Support',
        text: 'Get help whenever you need it.',
      },
    ],
  },
  sellerDocs: {
    title: 'Supported Seller Types & Required Documents',
    subtitle:
      'We support individuals, businesses, and agencies. Upload the required documents to get verified.',
    ctaLabel: 'View Details',
    image: '/images/home/owner-cta-banner.jpg',
    imageAlt: 'Property ownership verification documents and house model',
    types: [
      { name: 'Owner', docs: 'National ID or Passport + Property Title Deed / Ownership Certificate' },
      { name: 'Authorized Representative', docs: 'National ID or Passport + Signed Authorization Letter' },
      { name: 'Real Estate Agent', docs: 'National ID or Passport + Valid Agent License' },
      { name: 'Company', docs: 'Business Registration + Tax Clearance + Representative ID' },
    ],
  },
  process: {
    title: 'Property Submission & Approval Process',
    steps: [
      { icon: 'FileText', label: 'Submit Documents' },
      { icon: 'ShieldCheck', label: 'Verification by Betnet' },
      { icon: 'Landmark', label: 'Land Office Check' },
      { icon: 'UserCheck', label: 'Admin Approval' },
      { icon: 'Home', label: 'Your Property is Live' },
    ],
  },
  plans: {
    title: 'Subscription Plans & Payment Rules',
    subtitle: 'Choose the best plan for your needs. Pay securely with Telebirr or CBE.',
    tiers: [
      {
        key: 'starter',
        name: 'Starter Plan',
        price: 'Free',
        period: 'a month',
        limit: 'Up to 1 active listing',
        cta: 'Get Started',
        featured: false,
      },
      {
        key: 'growth',
        name: 'Growth Plan',
        price: 'ETB 1,500',
        period: 'per month',
        limit: 'Up to 10 active listings',
        cta: 'Choose Plan',
        featured: true,
        badge: 'Most Popular',
      },
      {
        key: 'agency',
        name: 'Agency Plan',
        price: 'ETB 15,000',
        period: 'per month',
        limit: 'Up to 50 active listings',
        cta: 'Choose Plan',
        featured: false,
      },
    ],
  },
  cta: {
    icon: 'Handshake',
    title: 'Start Selling Today!',
    subtitle: 'Join Betnet and turn your property into opportunity.',
    buttonLabel: 'Register Now',
    image: '/images/home/dest-addis-ababa.jpg',
    imageAlt: 'Addis Ababa city skyline at sunset',
  },
};


export const BUYERS_PAGE_CONTENT = {
  hero: {
    badge: 'For Buyers',
    titleBefore: 'Find Your Dream Home in ',
    titleGold: 'Ethiopia',
    subtitle: 'Explore verified houses, apartments and more across the country.',
    primaryLabel: 'Explore Properties',
    secondaryLabel: 'Create Buyer Account',
    image: '/images/home/dest-addis-ababa.jpg',
    imageAlt: 'Addis Ababa skyline and modern buildings',
  },
  howItWorks: {
    title: 'How Betnet Works',
    subtitle: 'Find, buy, and own your perfect home in just a few steps.',
    steps: [
      { icon: 'Search', label: 'Search Properties' },
      { icon: 'SlidersHorizontal', label: 'Apply Filters' },
      { icon: 'MapPin', label: 'View Locations' },
      { icon: 'MessageSquare', label: 'Contact Seller' },
      { icon: 'Home', label: 'Make an Offer' },
    ],
  },
  smartSearch: {
    title: 'Smart Search & Filters',
    subtitle: 'Find properties easily using location, price range, property type, and more.',
    image: '/images/home/type-apartment.png',
    imageAlt: 'Modern multi-story apartment building',
    checks: [
      'Search by location or name',
      'Filter by price and size',
      'Explore on interactive map',
    ],
  },
  whyChoose: {
    title: 'Why Choose Betnet?',
    subtitle: 'A better way to find and own property in Ethiopia.',
    cards: [
      { icon: 'ShieldCheck', title: 'Verified Properties', text: 'Trusted listings only.' },
      { icon: 'MapPin', title: 'Accurate Locations', text: 'Real Ethiopian map.' },
      { icon: 'Tag', title: 'Price Transparency', text: 'No hidden costs.' },
      { icon: 'Calendar', title: 'Book Visits', text: 'Schedule viewings with ease.' },
    ],
  },
  cta: {
    icon: 'Home',
    title: 'Your Dream Home is Just a Search Away!',
    subtitle: 'Start exploring now and find the perfect place.',
    buttonLabel: 'Browse Properties',
    image: '/images/guides/sellers-dusk-villa.jpg',
    imageAlt: 'Modern house illuminated at dusk',
  },
};


export const ABOUT_PAGE_CONTENT = {
  hero: {
    badge: 'About Betnet',
    titleBefore: 'Building a Better Real Estate Experience ',
    titleGold: 'in Ethiopia',
    subtitle:
      "Betnet is Ethiopia's trusted real estate marketplace, connecting buyers and sellers with transparency, security, and ease.",
    image: '/images/home/dest-addis-ababa.jpg',
    imageAlt: 'Addis Ababa skyline',
  },
  missionVision: [
    {
      key: 'mission',
      variant: 'navy',
      icon: 'Target',
      title: 'Our Mission',
      text: 'To make property discovery and transactions in Ethiopia easy, secure, and transparent.',
    },
    {
      key: 'vision',
      variant: 'cream',
      icon: 'Eye',
      title: 'Our Vision',
      text: 'To be the leading real estate platform in Ethiopia and beyond.',
    },
  ],
  challenges: {
    title: 'Challenges Betnet Addresses',
    cards: [
      { icon: 'ShieldCheck', title: 'Unverified Listings', text: 'Ensure only verified properties.' },
      { icon: 'MapPin', title: 'Inaccurate Locations', text: 'Show real map locations.' },
      { icon: 'Lock', title: 'Private Document Safety', text: 'Keep your data secure.' },
      { icon: 'Handshake', title: 'Transparent Process', text: 'Build trust in every transaction.' },
    ],
  },
  trust: {
    title: 'How We Build Trust',
    subtitle: 'Your trust is our priority. We ensure a safe and reliable platform through:',
    items: [
      { icon: 'ShieldCheck', label: 'Verified Properties' },
      { icon: 'Lock', label: 'Secure Transactions' },
      { icon: 'Headphones', label: 'Dedicated Support' },
      { icon: 'Users', label: 'Trusted Community' },
    ],
  },
  cta: {
    icon: 'MapPin',
    title: 'Explore Betnet',
    subtitle: 'Join our growing community and find your ideal property in Ethiopia.',
    buttonLabel: 'Start Your Journey',
    image: '/images/home/dest-addis-ababa.jpg',
    imageAlt: 'Addis Ababa skyline and monument',
  },
};
