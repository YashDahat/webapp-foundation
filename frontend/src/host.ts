// Gives feature libraries this site's API client and success messages. Imported once by main.tsx.
import { toast } from 'sonner';
import { configureHost } from '@yashdahat/foundation-web-core';
import apiClient from '@/api/client';

configureHost({ http: apiClient, notifySuccess: (message) => toast.success(message) });
