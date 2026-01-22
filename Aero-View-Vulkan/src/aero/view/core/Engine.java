package aero.view.core;

import aero.view.math.Vec3;
import aero.view.model.Triangle;
import aero.view.model.UavState;
import aero.view.bvh.BVHBuilder;
import aero.view.bvh.BVHFlattener;
import aero.view.bvh.BVHNode;
import aero.view.util.ModelLoader;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import java.io.FileInputStream;
import java.nio.channels.FileChannel;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.vulkan.EXTDebugUtils.*;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.vulkan.VK11.VK_API_VERSION_1_1;

public class Engine {
    // --- Vulkan Handles ---
    private VkInstance instance;
    private VkPhysicalDevice physicalDevice;
    private VkDevice device;
    private VkQueue graphicsQueue;
    private VkQueue presentQueue;
    private long surface;
    private long swapChain;
    private List<Long> swapChainImages;
    private int swapChainImageFormat;
    private VkExtent2D swapChainExtent;

    // --- Compute Resources ---
    private long storageImage, storageImageMemory, storageImageView;
    private long computePipeline, pipelineLayout, descriptorSetLayout, descriptorPool, descriptorSet;

    // --- Scene Buffers ---
    private long triangleBuffer, triangleMemory;
    private long materialBuffer, materialMemory;
    private long bvhBuffer, bvhMemory;
    private long cameraUbo, cameraUboMemory;
    private ByteBuffer cameraUboMapped;
    private int triangleCount = 0;

    // --- Command & Sync ---
    private long commandPool;
    private VkCommandBuffer commandBuffer;
    private long imageAvailableSemaphore, renderFinishedSemaphore, fence;
    private final Camera camera = new Camera();

    public void init(long windowHandle, PointerBuffer requiredExtensions) {
        System.out.println("[DEBUG] Engine.init basliyor...");
        try (MemoryStack stack = stackPush()) {
            createInstance(requiredExtensions);
            createSurface(windowHandle);
            pickPhysicalDevice();
            createLogicalDevice();
            createSwapChain();

            createStorageImage();
            createDescriptorSetLayout();
            createPipeline();
            createCommandPool();
            createCommandBuffer();
            createSyncObjects();

            System.out.println("[DEBUG] Vulkan cekirdegi hazir, sahne yukleniyor...");
            loadScene();

            System.out.println("[DEBUG] Kamera UBO hazirlaniyor...");
            createCameraUbo();

            System.out.println("[DEBUG] Descriptorlar baglaniyor...");
            createDescriptorPool();
            createDescriptorSet();
            updateDescriptorSet();
        }
        System.out.println("[DEBUG] Engine.init basariyla tamamlandi.");
    }

    public void drawFrame(UavState state) {
        try (MemoryStack stack = stackPush()) {
            vkWaitForFences(device, fence, true, Long.MAX_VALUE);
            IntBuffer pImageIndex = stack.ints(0);
            int result = vkAcquireNextImageKHR(device, swapChain, Long.MAX_VALUE, imageAvailableSemaphore, VK_NULL_HANDLE, pImageIndex);

            if (result == VK_ERROR_OUT_OF_DATE_KHR || result == VK_SUBOPTIMAL_KHR) return;
            if (result != VK_SUCCESS) throw new RuntimeException("Swap chain hatasi: " + result);

            int imageIndex = pImageIndex.get(0);
            vkResetFences(device, fence);

            updateCamera(state);

            vkResetCommandBuffer(commandBuffer, 0);
            VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO);
            vkBeginCommandBuffer(commandBuffer, beginInfo);

            transitionImageLayout(commandBuffer, storageImage, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_GENERAL);

            vkCmdBindPipeline(commandBuffer, VK_PIPELINE_BIND_POINT_COMPUTE, computePipeline);
            vkCmdBindDescriptorSets(commandBuffer, VK_PIPELINE_BIND_POINT_COMPUTE, pipelineLayout, 0, stack.longs(descriptorSet), null);

            ByteBuffer pc = stack.malloc(4); pc.putInt(0, triangleCount); pc.flip();
            vkCmdPushConstants(commandBuffer, pipelineLayout, VK_SHADER_STAGE_COMPUTE_BIT, 0, pc);

            vkCmdDispatch(commandBuffer, (swapChainExtent.width() + 7) / 8, (swapChainExtent.height() + 7) / 8, 1);

            transitionImageLayout(commandBuffer, storageImage, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);

            long swapchainImage = swapChainImages.get(imageIndex);
            transitionImageLayout(commandBuffer, swapchainImage, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);

            VkImageBlit.Buffer blit = VkImageBlit.calloc(1, stack);
            blit.srcSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
            blit.srcOffsets(1).set(swapChainExtent.width(), swapChainExtent.height(), 1);
            blit.dstSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
            blit.dstOffsets(1).set(swapChainExtent.width(), swapChainExtent.height(), 1);

            vkCmdBlitImage(commandBuffer, storageImage, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, swapchainImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, blit, VK_FILTER_NEAREST);
            transitionImageLayout(commandBuffer, swapchainImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);

            vkEndCommandBuffer(commandBuffer);

            VkSubmitInfo submitInfo = VkSubmitInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_SUBMIT_INFO)
                    .pWaitSemaphores(stack.longs(imageAvailableSemaphore))
                    .pWaitDstStageMask(stack.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT))
                    .pCommandBuffers(stack.pointers(commandBuffer))
                    .pSignalSemaphores(stack.longs(renderFinishedSemaphore));

            vkQueueSubmit(graphicsQueue, submitInfo, fence);

            VkPresentInfoKHR presentInfo = VkPresentInfoKHR.calloc(stack).sType(VK_STRUCTURE_TYPE_PRESENT_INFO_KHR)
                    .pWaitSemaphores(stack.longs(renderFinishedSemaphore))
                    .swapchainCount(1).pSwapchains(stack.longs(swapChain)).pImageIndices(pImageIndex);
            vkQueuePresentKHR(presentQueue, presentInfo);
        }
    }

    private void loadScene() {
        System.out.println("[DEBUG] Sahne dosyalari okunuyor...");
        List<Triangle> triangles = ModelLoader.loadModel("Aero-View-Vulkan/assets/models/tb2.glb");
        triangleCount = triangles.size();
        System.out.println("[DEBUG] Model yuklendi. Ucgen sayisi: " + triangleCount);

        System.out.println("[DEBUG] BVH insa ediliyor...");
        List<aero.view.model.Hittable> hittables = new ArrayList<>(triangles);
        aero.view.model.Hittable root = BVHBuilder.build(hittables);

        System.out.println("[DEBUG] BVH duzlestiriliyor...");
        BVHFlattener flattener = new BVHFlattener();
        ByteBuffer bvhData = flattener.flatten(root);
        System.out.println("[DEBUG] BVH duzlestirme bitti. BVH Boyutu: " + bvhData.remaining() + " bytes");

        createSceneBuffers(flattener.flattenedTriangles, bvhData);
    }

    private void createSceneBuffers(List<Triangle> sortedTriangles, ByteBuffer bvhData) {
        try (MemoryStack stack = stackPush()) {
            int triCount = sortedTriangles.size();
            this.triangleCount = triCount;

            long triBufferSize = (long) triCount * 3 * 4 * Float.BYTES;
            long matBufferSize = (long) triCount * 4 * Float.BYTES;
            long bvhSize = bvhData.remaining();

            System.out.println("=== STAGING BUFFER YONTEMI BASLIYOR ===");

            // 1. TRIANGLE BUFFER
            System.out.println("[DEBUG] 1/3: Triangle Buffer yukleniyor...");
            FloatBuffer triFB = memAllocFloat(triCount * 3 * 4);
            for (Triangle t : sortedTriangles) {
                t.v0.storeTo(triFB); triFB.put(0.0f);
                t.v1.storeTo(triFB); triFB.put(0.0f);
                t.v2.storeTo(triFB); triFB.put(0.0f);
            }
            triFB.flip();
            // Staging Buffer ile yükle
            BufferResult triRes = createAndUploadBuffer(triBufferSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, triFB);
            triangleBuffer = triRes.buffer; triangleMemory = triRes.memory;
            memFree(triFB);

            // 2. MATERIAL BUFFER
            System.out.println("[DEBUG] 2/3: Material Buffer yukleniyor...");
            FloatBuffer matFB = memAllocFloat(triCount * 4);
            for (Triangle t : sortedTriangles) {
                matFB.put(t.r).put(t.g).put(t.b).put(t.materialType);
            }
            matFB.flip();
            // Staging Buffer ile yükle
            BufferResult matRes = createAndUploadBuffer(matBufferSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, matFB);
            materialBuffer = matRes.buffer; materialMemory = matRes.memory;
            memFree(matFB);

            // 3. BVH BUFFER
            System.out.println("[DEBUG] 3/3: BVH Buffer yukleniyor...");
            // Staging Buffer ile yükle
            BufferResult bvhRes = createAndUploadBuffer(bvhSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, bvhData);
            bvhBuffer = bvhRes.buffer; bvhMemory = bvhRes.memory;

            System.out.println("[DEBUG] TUM BUFFERLAR GUVENLI SEKILDE YUKLENDI!");
        }
    }

    // --- STAGING BUFFER UTILS (ÇÖKME ÖNLEYİCİ) ---

    private static class BufferResult { long buffer; long memory; }

    private BufferResult createAndUploadBuffer(long size, int usage, java.nio.Buffer data) {
        try (MemoryStack stack = stackPush()) {
            // 1. Staging Buffer Oluştur (Host Visible - CPU Yazabilir)
            LongBuffer pStagingBuf = stack.mallocLong(1);
            LongBuffer pStagingMem = stack.mallocLong(1);
            createBuffer(size, VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,
                    pStagingBuf, pStagingMem);
            long stagingBuffer = pStagingBuf.get(0);
            long stagingMemory = pStagingMem.get(0);

            // 2. Veriyi Staging Buffer'a Kopyala (Map -> memcpy -> Unmap)
            PointerBuffer pData = stack.mallocPointer(1);
            int res = vkMapMemory(device, stagingMemory, 0, size, 0, pData);
            if (res != VK_SUCCESS) throw new RuntimeException("Staging map hatasi: " + res);

            long destAddr = pData.get(0);
            long srcAddr = memAddress(data);
            memCopy(srcAddr, destAddr, size);
            vkUnmapMemory(device, stagingMemory);

            // 3. Gerçek GPU Buffer'ı Oluştur (Device Local - Hızlı Erişim)
            LongBuffer pDeviceBuf = stack.mallocLong(1);
            LongBuffer pDeviceMem = stack.mallocLong(1);
            createBuffer(size, usage | VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                    VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT,
                    pDeviceBuf, pDeviceMem);
            long deviceBuffer = pDeviceBuf.get(0);
            long deviceMemory = pDeviceMem.get(0);

            // 4. Staging -> Device Kopyalama Komutu
            copyBuffer(stagingBuffer, deviceBuffer, size);

            // 5. Staging Buffer'ı Temizle
            vkDestroyBuffer(device, stagingBuffer, null);
            vkFreeMemory(device, stagingMemory, null);

            BufferResult result = new BufferResult();
            result.buffer = deviceBuffer;
            result.memory = deviceMemory;
            return result;
        }
    }

    private void copyBuffer(long srcBuffer, long dstBuffer, long size) {
        try (MemoryStack stack = stackPush()) {
            // Tek seferlik komut bufferı
            VkCommandBufferAllocateInfo allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
                    .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandPool(commandPool).commandBufferCount(1);

            PointerBuffer pCommandBuffer = stack.mallocPointer(1);
            vkAllocateCommandBuffers(device, allocInfo, pCommandBuffer);
            VkCommandBuffer cmdBuffer = new VkCommandBuffer(pCommandBuffer.get(0), device);

            VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)
                    .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);

            vkBeginCommandBuffer(cmdBuffer, beginInfo);

            VkBufferCopy.Buffer copyRegion = VkBufferCopy.calloc(1, stack);
            copyRegion.srcOffset(0);
            copyRegion.dstOffset(0);
            copyRegion.size(size);

            vkCmdCopyBuffer(cmdBuffer, srcBuffer, dstBuffer, copyRegion);
            vkEndCommandBuffer(cmdBuffer);

            VkSubmitInfo submitInfo = VkSubmitInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_SUBMIT_INFO)
                    .pCommandBuffers(pCommandBuffer);

            vkQueueSubmit(graphicsQueue, submitInfo, VK_NULL_HANDLE);
            vkQueueWaitIdle(graphicsQueue); // Kopyalama bitene kadar bekle

            vkFreeCommandBuffers(device, commandPool, pCommandBuffer);
        }
    }

    private void createBuffer(long size, int usage, int props, LongBuffer pBuf, LongBuffer pMem) {
        try(MemoryStack stack = stackPush()) {
            VkBufferCreateInfo bufInfo = VkBufferCreateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO).size(size).usage(usage).sharingMode(VK_SHARING_MODE_EXCLUSIVE);
            vkCreateBuffer(device, bufInfo, null, pBuf);

            VkMemoryRequirements memReq = VkMemoryRequirements.malloc(stack);
            vkGetBufferMemoryRequirements(device, pBuf.get(0), memReq);

            VkMemoryAllocateInfo allocInfo = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(memReq.size())
                    .memoryTypeIndex(findMemoryType(memReq.memoryTypeBits(), props));
            vkAllocateMemory(device, allocInfo, null, pMem);
            vkBindBufferMemory(device, pBuf.get(0), pMem.get(0), 0);
        }
    }

    // --- VULKAN BOILERPLATE  ---
    private int findMemoryType(int f,int p){try(MemoryStack s=stackPush()){VkPhysicalDeviceMemoryProperties m=VkPhysicalDeviceMemoryProperties.malloc(s);vkGetPhysicalDeviceMemoryProperties(physicalDevice,m);for(int i=0;i<m.memoryTypeCount();i++)if((f&(1<<i))!=0&&(m.memoryTypes(i).propertyFlags()&p)==p)return i;}throw new RuntimeException("MemType yok");}
    private void createCameraUbo(){try(MemoryStack s=stackPush()){LongBuffer b=s.mallocLong(1),m=s.mallocLong(1);createBuffer(80,VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT,VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT|VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,b,m);cameraUbo=b.get(0);cameraUboMemory=m.get(0);PointerBuffer p=s.mallocPointer(1);vkMapMemory(device,cameraUboMemory,0,80,0,p);cameraUboMapped=p.getByteBuffer(0,80);}}
    private void updateCamera(UavState st){camera.updateFromState(st,1280f/720f);camera.getOrigin().store(0,cameraUboMapped);camera.getLowerLeft().store(16,cameraUboMapped);camera.getHorizontal().store(32,cameraUboMapped);camera.getVertical().store(48,cameraUboMapped);cameraUboMapped.putInt(64,0);}
    private ByteBuffer loadShader(String p)throws IOException{try(FileInputStream f=new FileInputStream(p);FileChannel c=f.getChannel()){ByteBuffer b=ByteBuffer.allocateDirect((int)c.size());while(c.read(b)>0);return b.flip();}}
    private void transitionImageLayout(VkCommandBuffer cb,long img,int oldL,int newL){try(MemoryStack s=stackPush()){VkImageMemoryBarrier.Buffer b=VkImageMemoryBarrier.calloc(1,s).sType(VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER).oldLayout(oldL).newLayout(newL).srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED).dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED).image(img).subresourceRange(r->r.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).levelCount(1).layerCount(1));int src=0,dst=0;if(oldL==VK_IMAGE_LAYOUT_UNDEFINED&&newL==VK_IMAGE_LAYOUT_GENERAL){b.srcAccessMask(0);b.dstAccessMask(VK_ACCESS_SHADER_WRITE_BIT);src=VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT;dst=VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT;}else if(oldL==VK_IMAGE_LAYOUT_GENERAL&&newL==VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL){b.srcAccessMask(VK_ACCESS_SHADER_WRITE_BIT);b.dstAccessMask(VK_ACCESS_TRANSFER_READ_BIT);src=VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT;dst=VK_PIPELINE_STAGE_TRANSFER_BIT;}else if(oldL==VK_IMAGE_LAYOUT_UNDEFINED&&newL==VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL){b.srcAccessMask(0);b.dstAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT);src=VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT;dst=VK_PIPELINE_STAGE_TRANSFER_BIT;}else if(oldL==VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL&&newL==VK_IMAGE_LAYOUT_PRESENT_SRC_KHR){b.srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT);b.dstAccessMask(0);src=VK_PIPELINE_STAGE_TRANSFER_BIT;dst=VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT;}vkCmdPipelineBarrier(cb,src,dst,0,null,null,b);}}
    private int getGraphicsQueueFamilyIndex(){try(MemoryStack s=stackPush()){IntBuffer c=s.ints(0);vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice,c,null);VkQueueFamilyProperties.Buffer p=VkQueueFamilyProperties.malloc(c.get(0),s);vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice,c,p);for(int i=0;i<p.capacity();i++)if((p.get(i).queueFlags()&VK_QUEUE_GRAPHICS_BIT)!=0)return i;}return -1;}
    public void cleanup(){if(device!=null)vkDeviceWaitIdle(device);vkDestroyDevice(device,null);vkDestroyInstance(instance,null);}
    private void createInstance(PointerBuffer req) {try(MemoryStack s = stackPush()){ VkInstanceCreateInfo ci=VkInstanceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO).pApplicationInfo(VkApplicationInfo.calloc(s).sType(VK_STRUCTURE_TYPE_APPLICATION_INFO).pApplicationName(s.UTF8("RayTracer")).apiVersion(VK_API_VERSION_1_1)).ppEnabledExtensionNames(req); PointerBuffer p=s.mallocPointer(1); vkCreateInstance(ci,null,p); instance=new VkInstance(p.get(0),ci); }}
    private void createSurface(long h) {try(MemoryStack s=stackPush()){ LongBuffer p=s.mallocLong(1); org.lwjgl.glfw.GLFWVulkan.glfwCreateWindowSurface(instance,h,null,p); surface=p.get(0); }}
    private void pickPhysicalDevice() {try(MemoryStack s=stackPush()){ IntBuffer c=s.ints(0); vkEnumeratePhysicalDevices(instance,c,null); PointerBuffer p=s.mallocPointer(c.get(0)); vkEnumeratePhysicalDevices(instance,c,p); physicalDevice=new VkPhysicalDevice(p.get(0),instance); }}
    private void createLogicalDevice() {try(MemoryStack s=stackPush()){int qIdx=-1; IntBuffer c=s.ints(0); vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice,c,null);VkQueueFamilyProperties.Buffer qp=VkQueueFamilyProperties.malloc(c.get(0),s); vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice,c,qp);for(int i=0;i<qp.capacity();i++){ IntBuffer sup=s.ints(0); vkGetPhysicalDeviceSurfaceSupportKHR(physicalDevice,i,surface,sup); if((qp.get(i).queueFlags()&(VK_QUEUE_GRAPHICS_BIT|VK_QUEUE_COMPUTE_BIT))!=0 && sup.get(0)==VK_TRUE){ qIdx=i; break;}}if(qIdx==-1) throw new RuntimeException("Queue bulunamadi");PointerBuffer ext=s.mallocPointer(1); ext.put(s.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME)).flip();VkDeviceCreateInfo dci=VkDeviceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO).pQueueCreateInfos(VkDeviceQueueCreateInfo.calloc(1,s).sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO).queueFamilyIndex(qIdx).pQueuePriorities(s.floats(1.0f))).ppEnabledExtensionNames(ext).pEnabledFeatures(VkPhysicalDeviceFeatures.calloc(s));PointerBuffer p=s.mallocPointer(1); vkCreateDevice(physicalDevice,dci,null,p); device=new VkDevice(p.get(0),physicalDevice,dci);PointerBuffer pq=s.mallocPointer(1); vkGetDeviceQueue(device,qIdx,0,pq); graphicsQueue=new VkQueue(pq.get(0),device); presentQueue=graphicsQueue;}}
    private void createSwapChain() {try(MemoryStack s=stackPush()){swapChainExtent=VkExtent2D.create().set(1280,720); swapChainImageFormat=VK_FORMAT_B8G8R8A8_SRGB;VkSwapchainCreateInfoKHR ci=VkSwapchainCreateInfoKHR.calloc(s).sType(VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR).surface(surface).minImageCount(2).imageFormat(swapChainImageFormat).imageColorSpace(VK_COLOR_SPACE_SRGB_NONLINEAR_KHR).imageExtent(swapChainExtent).imageArrayLayers(1).imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT|VK_IMAGE_USAGE_TRANSFER_DST_BIT).preTransform(VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR).compositeAlpha(VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR).presentMode(VK_PRESENT_MODE_FIFO_KHR).clipped(true);LongBuffer p=s.mallocLong(1); vkCreateSwapchainKHR(device,ci,null,p); swapChain=p.get(0);IntBuffer c=s.ints(0); vkGetSwapchainImagesKHR(device,swapChain,c,null); LongBuffer pi=s.mallocLong(c.get(0)); vkGetSwapchainImagesKHR(device,swapChain,c,pi);swapChainImages=new ArrayList<>(); for(int i=0;i<c.get(0);i++) swapChainImages.add(pi.get(i));}}
    private void createStorageImage() {try(MemoryStack s=stackPush()){VkImageCreateInfo ici=VkImageCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO).imageType(VK_IMAGE_TYPE_2D).format(VK_FORMAT_R8G8B8A8_UNORM).extent(e->e.width(1280).height(720).depth(1)).mipLevels(1).arrayLayers(1).samples(VK_SAMPLE_COUNT_1_BIT).tiling(VK_IMAGE_TILING_OPTIMAL).usage(VK_IMAGE_USAGE_STORAGE_BIT|VK_IMAGE_USAGE_TRANSFER_SRC_BIT);LongBuffer p=s.mallocLong(1); vkCreateImage(device,ici,null,p); storageImage=p.get(0);VkMemoryRequirements mr=VkMemoryRequirements.malloc(s); vkGetImageMemoryRequirements(device,storageImage,mr);VkMemoryAllocateInfo mai=VkMemoryAllocateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO).allocationSize(mr.size()).memoryTypeIndex(findMemoryType(mr.memoryTypeBits(),VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT));LongBuffer pm=s.mallocLong(1); vkAllocateMemory(device,mai,null,pm); storageImageMemory=pm.get(0); vkBindImageMemory(device,storageImage,storageImageMemory,0);VkImageViewCreateInfo vci=VkImageViewCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO).image(storageImage).viewType(VK_IMAGE_VIEW_TYPE_2D).format(VK_FORMAT_R8G8B8A8_UNORM).subresourceRange(r->r.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).levelCount(1).layerCount(1));LongBuffer pv=s.mallocLong(1); vkCreateImageView(device,vci,null,pv); storageImageView=pv.get(0);}}
    private void createDescriptorSetLayout() {try(MemoryStack s=stackPush()){VkDescriptorSetLayoutBinding.Buffer b=VkDescriptorSetLayoutBinding.calloc(5,s);b.get(0).binding(0).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_IMAGE).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);b.get(1).binding(1).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);b.get(2).binding(2).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);b.get(3).binding(3).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);b.get(4).binding(4).descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(1).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);LongBuffer p=s.mallocLong(1); vkCreateDescriptorSetLayout(device,VkDescriptorSetLayoutCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO).pBindings(b),null,p); descriptorSetLayout=p.get(0);}}
    private void createPipeline() {try(MemoryStack s=stackPush()){ByteBuffer code=loadShader("Aero-View-Vulkan/assets/shaders/compute_with_dynamic_light_source.spv");LongBuffer pm=s.mallocLong(1); vkCreateShaderModule(device,VkShaderModuleCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO).pCode(code),null,pm); long mod=pm.get(0);VkPushConstantRange.Buffer pc=VkPushConstantRange.calloc(1,s).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT).size(4);LongBuffer pl=s.mallocLong(1); vkCreatePipelineLayout(device,VkPipelineLayoutCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO).pSetLayouts(s.longs(descriptorSetLayout)).pPushConstantRanges(pc),null,pl); pipelineLayout=pl.get(0);LongBuffer pp=s.mallocLong(1); vkCreateComputePipelines(device,VK_NULL_HANDLE,VkComputePipelineCreateInfo.calloc(1,s).sType(VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO).layout(pipelineLayout).stage(st->st.sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO).stage(VK_SHADER_STAGE_COMPUTE_BIT).module(mod).pName(s.UTF8("main"))),null,pp); computePipeline=pp.get(0);vkDestroyShaderModule(device,mod,null);} catch(IOException e){ throw new RuntimeException(e); }}
    private void createDescriptorPool(){try(MemoryStack s=stackPush()){VkDescriptorPoolSize.Buffer sz=VkDescriptorPoolSize.calloc(3,s);sz.get(0).type(VK_DESCRIPTOR_TYPE_STORAGE_IMAGE).descriptorCount(1);sz.get(1).type(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(3);sz.get(2).type(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(1);LongBuffer p=s.mallocLong(1);vkCreateDescriptorPool(device,VkDescriptorPoolCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO).pPoolSizes(sz).maxSets(1),null,p);descriptorPool=p.get(0);}}
    private void createDescriptorSet(){try(MemoryStack s=stackPush()){LongBuffer p=s.mallocLong(1);vkAllocateDescriptorSets(device,VkDescriptorSetAllocateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO).descriptorPool(descriptorPool).pSetLayouts(s.longs(descriptorSetLayout)),p);descriptorSet=p.get(0);}}
    private void updateDescriptorSet(){try(MemoryStack s=stackPush()){VkWriteDescriptorSet.Buffer w=VkWriteDescriptorSet.calloc(5,s);w.get(0).sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET).dstSet(descriptorSet).dstBinding(0).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_IMAGE).descriptorCount(1).pImageInfo(VkDescriptorImageInfo.calloc(1,s).imageLayout(VK_IMAGE_LAYOUT_GENERAL).imageView(storageImageView));w.get(1).sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET).dstSet(descriptorSet).dstBinding(1).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).pBufferInfo(VkDescriptorBufferInfo.calloc(1,s).buffer(triangleBuffer).range(VK_WHOLE_SIZE));w.get(2).sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET).dstSet(descriptorSet).dstBinding(2).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).pBufferInfo(VkDescriptorBufferInfo.calloc(1,s).buffer(materialBuffer).range(VK_WHOLE_SIZE));w.get(3).sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET).dstSet(descriptorSet).dstBinding(3).descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1).pBufferInfo(VkDescriptorBufferInfo.calloc(1,s).buffer(bvhBuffer).range(VK_WHOLE_SIZE));w.get(4).sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET).dstSet(descriptorSet).dstBinding(4).descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(1).pBufferInfo(VkDescriptorBufferInfo.calloc(1,s).buffer(cameraUbo).range(VK_WHOLE_SIZE));vkUpdateDescriptorSets(device,w,null);}}
    private void createCommandPool(){try(MemoryStack s=stackPush()){LongBuffer p=s.mallocLong(1);vkCreateCommandPool(device,VkCommandPoolCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO).queueFamilyIndex(getGraphicsQueueFamilyIndex()).flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT),null,p);commandPool=p.get(0);}}
    private void createCommandBuffer(){try(MemoryStack s=stackPush()){PointerBuffer p=s.mallocPointer(1);vkAllocateCommandBuffers(device,VkCommandBufferAllocateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO).commandPool(commandPool).level(VK_COMMAND_BUFFER_LEVEL_PRIMARY).commandBufferCount(1),p);commandBuffer=new VkCommandBuffer(p.get(0),device);}}
    private void createSyncObjects(){try(MemoryStack s=stackPush()){LongBuffer p=s.mallocLong(1);vkCreateSemaphore(device,VkSemaphoreCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO),null,p);imageAvailableSemaphore=p.get(0);vkCreateSemaphore(device,VkSemaphoreCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO),null,p);renderFinishedSemaphore=p.get(0);vkCreateFence(device,VkFenceCreateInfo.calloc(s).sType(VK_STRUCTURE_TYPE_FENCE_CREATE_INFO).flags(VK_FENCE_CREATE_SIGNALED_BIT),null,p);fence=p.get(0);}}
}