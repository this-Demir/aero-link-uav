package aero.view.core;

import aero.view.model.UavState;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;

public class Engine {
    private VkInstance instance;
    private VkPhysicalDevice physicalDevice;
    private VkDevice device;
    private VkQueue graphicsQueue;
    private long surface;
    private long swapChain;
    private List<Long> swapChainImages;
    private List<Long> swapChainImageViews;
    private List<Long> swapChainFramebuffers;
    private int swapChainImageFormat;
    private VkExtent2D swapChainExtent;
    private long renderPass;

    // Pipeline Yapıları
    private long pipelineLayout;
    private long graphicsPipeline;

    // Komut ve Senkronizasyon
    private long commandPool;
    private List<VkCommandBuffer> commandBuffers;
    private long imageAvailableSemaphore;
    private long renderFinishedSemaphore;
    private long inFlightFence;

    public void init(long windowHandle, PointerBuffer requiredExtensions) {
        System.out.println("[Debug] Vulkan başlatma süreci başladı...");
        createInstance(requiredExtensions);
        createSurface(windowHandle);
        pickPhysicalDevice();
        createLogicalDevice();
        createSwapChain();
        createImageViews();
        createRenderPass();
        createGraphicsPipeline();
        createFramebuffers();
        createCommandPool();
        createCommandBuffers();
        createSyncObjects();
        System.out.println("[Debug] Vulkan kurulumu başarıyla tamamlandı.");
    }

    private void createInstance(PointerBuffer requiredExtensions) {
        try (MemoryStack stack = stackPush()) {
            VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_APPLICATION_INFO)
                    .pApplicationName(stack.UTF8("Aero-View"))
                    .apiVersion(VK_API_VERSION_1_0);

            VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
                    .pApplicationInfo(appInfo)
                    .ppEnabledExtensionNames(requiredExtensions);

            PointerBuffer pInstance = stack.mallocPointer(1);
            vkCreateInstance(createInfo, null, pInstance);
            instance = new VkInstance(pInstance.get(0), createInfo);
            System.out.println("[Vulkan] Instance hazır.");
        }
    }

    private void createSurface(long windowHandle) {
        try (MemoryStack stack = stackPush()) {
            LongBuffer pSurface = stack.mallocLong(1);
            org.lwjgl.glfw.GLFWVulkan.glfwCreateWindowSurface(instance, windowHandle, null, pSurface);
            surface = pSurface.get(0);
        }
    }

    private void pickPhysicalDevice() {
        try (MemoryStack stack = stackPush()) {
            IntBuffer deviceCount = stack.ints(0);
            vkEnumeratePhysicalDevices(instance, deviceCount, null);
            PointerBuffer ppPhysicalDevices = stack.mallocPointer(deviceCount.get(0));
            vkEnumeratePhysicalDevices(instance, deviceCount, ppPhysicalDevices);
            physicalDevice = new VkPhysicalDevice(ppPhysicalDevices.get(0), instance);

            VkPhysicalDeviceProperties props = VkPhysicalDeviceProperties.malloc(stack);
            vkGetPhysicalDeviceProperties(physicalDevice, props);
            System.out.println("[Vulkan] GPU Seçildi: " + props.deviceNameString());
        }
    }

    private void createLogicalDevice() {
        try (MemoryStack stack = stackPush()) {
            int queueFamilyIndex = findQueueFamilies(physicalDevice);
            VkDeviceQueueCreateInfo.Buffer queueCreateInfo = VkDeviceQueueCreateInfo.calloc(1, stack)
                    .sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO)
                    .queueFamilyIndex(queueFamilyIndex)
                    .pQueuePriorities(stack.floats(1.0f));

            PointerBuffer extensions = stack.mallocPointer(1);
            extensions.put(0, stack.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME));

            VkDeviceCreateInfo createInfo = VkDeviceCreateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
                    .pQueueCreateInfos(queueCreateInfo)
                    .ppEnabledExtensionNames(extensions)
                    .pEnabledFeatures(VkPhysicalDeviceFeatures.calloc(stack));

            PointerBuffer pDevice = stack.mallocPointer(1);
            vkCreateDevice(physicalDevice, createInfo, null, pDevice);
            device = new VkDevice(pDevice.get(0), physicalDevice, createInfo);

            PointerBuffer pQueue = stack.mallocPointer(1);
            vkGetDeviceQueue(device, queueFamilyIndex, 0, pQueue);
            graphicsQueue = new VkQueue(pQueue.get(0), device);
        }
    }

    private void createSwapChain() {
        try (MemoryStack stack = stackPush()) {
            swapChainExtent = VkExtent2D.calloc().set(1280, 720);
            swapChainImageFormat = VK_FORMAT_B8G8R8A8_SRGB;
            VkSwapchainCreateInfoKHR createInfo = VkSwapchainCreateInfoKHR.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR)
                    .surface(surface)
                    .minImageCount(3)
                    .imageFormat(swapChainImageFormat)
                    .imageColorSpace(VK_COLOR_SPACE_SRGB_NONLINEAR_KHR)
                    .imageExtent(swapChainExtent)
                    .imageArrayLayers(1)
                    .imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT)
                    .imageSharingMode(VK_SHARING_MODE_EXCLUSIVE)
                    .preTransform(VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR)
                    .compositeAlpha(VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR)
                    .presentMode(VK_PRESENT_MODE_FIFO_KHR)
                    .clipped(true);

            LongBuffer pSwapChain = stack.mallocLong(1);
            vkCreateSwapchainKHR(device, createInfo, null, pSwapChain);
            swapChain = pSwapChain.get(0);

            IntBuffer imageCount = stack.ints(0);
            vkGetSwapchainImagesKHR(device, swapChain, imageCount, null);
            LongBuffer pImages = stack.mallocLong(imageCount.get(0));
            vkGetSwapchainImagesKHR(device, swapChain, imageCount, pImages);
            swapChainImages = new ArrayList<>();
            for (int i = 0; i < pImages.capacity(); i++) swapChainImages.add(pImages.get(i));
        }
    }

    private void createImageViews() {
        swapChainImageViews = new ArrayList<>();
        try (MemoryStack stack = stackPush()) {
            for (long image : swapChainImages) {
                VkImageViewCreateInfo info = VkImageViewCreateInfo.calloc(stack)
                        .sType(VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO).image(image)
                        .viewType(VK_IMAGE_VIEW_TYPE_2D).format(swapChainImageFormat)
                        .subresourceRange(r -> r.aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).levelCount(1).layerCount(1));
                LongBuffer pView = stack.mallocLong(1);
                vkCreateImageView(device, info, null, pView);
                swapChainImageViews.add(pView.get(0));
            }
        }
    }

    private void createRenderPass() {
        try (MemoryStack stack = stackPush()) {
            VkAttachmentDescription.Buffer attachment = VkAttachmentDescription.calloc(1, stack)
                    .format(swapChainImageFormat).samples(VK_SAMPLE_COUNT_1_BIT)
                    .loadOp(VK_ATTACHMENT_LOAD_OP_CLEAR).storeOp(VK_ATTACHMENT_STORE_OP_STORE)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED).finalLayout(VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
            VkAttachmentReference.Buffer ref = VkAttachmentReference.calloc(1, stack).attachment(0).layout(VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            VkSubpassDescription.Buffer subpass = VkSubpassDescription.calloc(1, stack)
                    .pipelineBindPoint(VK_PIPELINE_BIND_POINT_GRAPHICS)
                    .colorAttachmentCount(1)
                    .pColorAttachments(ref);

            VkRenderPassCreateInfo info = VkRenderPassCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO).pAttachments(attachment).pSubpasses(subpass);
            LongBuffer pPass = stack.mallocLong(1);
            vkCreateRenderPass(device, info, null, pPass);
            renderPass = pPass.get(0);
        }
    }

    private void createGraphicsPipeline() {
        try (MemoryStack stack = stackPush()) {
            ByteBuffer vertCode = readFile("Aero-View-Vulkan/assets/shaders/vert.spv");
            ByteBuffer fragCode = readFile("Aero-View-Vulkan/assets/shaders/frag.spv");

            long vertModule = createShaderModule(vertCode);
            long fragModule = createShaderModule(fragCode);

            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
            stages.get(0).sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO).stage(VK_SHADER_STAGE_VERTEX_BIT).module(vertModule).pName(stack.UTF8("main"));
            stages.get(1).sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO).stage(VK_SHADER_STAGE_FRAGMENT_BIT).module(fragModule).pName(stack.UTF8("main"));

            VkPipelineVertexInputStateCreateInfo vertexInput = VkPipelineVertexInputStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO);
            VkPipelineInputAssemblyStateCreateInfo inputAssembly = VkPipelineInputAssemblyStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO).topology(VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST);

            VkViewport.Buffer viewport = VkViewport.calloc(1, stack).x(0).y(0).width(swapChainExtent.width()).height(swapChainExtent.height()).minDepth(0).maxDepth(1);
            VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
            scissor.offset(o -> o.set(0, 0)).extent(swapChainExtent);
            VkPipelineViewportStateCreateInfo viewportState = VkPipelineViewportStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO).pViewports(viewport).pScissors(scissor);

            VkPipelineRasterizationStateCreateInfo rasterizer = VkPipelineRasterizationStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO).lineWidth(1.0f).cullMode(VK_CULL_MODE_BACK_BIT).frontFace(VK_FRONT_FACE_CLOCKWISE);
            VkPipelineMultisampleStateCreateInfo multisample = VkPipelineMultisampleStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO).rasterizationSamples(VK_SAMPLE_COUNT_1_BIT);
            VkPipelineColorBlendAttachmentState.Buffer colorBlendAttr = VkPipelineColorBlendAttachmentState.calloc(1, stack).colorWriteMask(VK_COLOR_COMPONENT_R_BIT | VK_COLOR_COMPONENT_G_BIT | VK_COLOR_COMPONENT_B_BIT | VK_COLOR_COMPONENT_A_BIT).blendEnable(false);
            VkPipelineColorBlendStateCreateInfo colorBlend = VkPipelineColorBlendStateCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO).pAttachments(colorBlendAttr);

            // Push Constant Aralığı Tanımlama (mat4 = 64 byte)
            VkPushConstantRange.Buffer pushConstantRange = VkPushConstantRange.calloc(1, stack)
                    .stageFlags(VK_SHADER_STAGE_VERTEX_BIT)
                    .offset(0)
                    .size(64);

            VkPipelineLayoutCreateInfo layoutInfo = VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO)
                    .pPushConstantRanges(pushConstantRange);

            LongBuffer pLayout = stack.mallocLong(1);
            vkCreatePipelineLayout(device, layoutInfo, null, pLayout);
            pipelineLayout = pLayout.get(0);

            VkGraphicsPipelineCreateInfo.Buffer pipeInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack).sType(VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO)
                    .pStages(stages).pVertexInputState(vertexInput).pInputAssemblyState(inputAssembly).pViewportState(viewportState).pRasterizationState(rasterizer).pMultisampleState(multisample).pColorBlendState(colorBlend).layout(pipelineLayout).renderPass(renderPass).subpass(0);
            LongBuffer pPipe = stack.mallocLong(1);
            vkCreateGraphicsPipelines(device, VK_NULL_HANDLE, pipeInfo, null, pPipe);
            graphicsPipeline = pPipe.get(0);

            vkDestroyShaderModule(device, vertModule, null);
            vkDestroyShaderModule(device, fragModule, null);
            System.out.println("[Vulkan] Graphics Pipeline hazır.");
        }
    }

    private long createShaderModule(ByteBuffer code) {
        try (MemoryStack stack = stackPush()) {
            VkShaderModuleCreateInfo info = VkShaderModuleCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO).pCode(code);
            LongBuffer pMod = stack.mallocLong(1);
            vkCreateShaderModule(device, info, null, pMod);
            return pMod.get(0);
        }
    }

    private ByteBuffer readFile(String path) {
        try {
            byte[] bytes = Files.readAllBytes(Paths.get(path));
            ByteBuffer buffer = org.lwjgl.BufferUtils.createByteBuffer(bytes.length);
            buffer.put(bytes).flip();
            return buffer;
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private void createFramebuffers() {
        swapChainFramebuffers = new ArrayList<>();
        try (MemoryStack stack = stackPush()) {
            for (long view : swapChainImageViews) {
                VkFramebufferCreateInfo info = VkFramebufferCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO).renderPass(renderPass).pAttachments(stack.longs(view)).width(swapChainExtent.width()).height(swapChainExtent.height()).layers(1);
                LongBuffer pFb = stack.mallocLong(1);
                vkCreateFramebuffer(device, info, null, pFb);
                swapChainFramebuffers.add(pFb.get(0));
            }
        }
    }

    private void createCommandPool() {
        try (MemoryStack stack = stackPush()) {
            VkCommandPoolCreateInfo info = VkCommandPoolCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO).queueFamilyIndex(findQueueFamilies(physicalDevice)).flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT);
            LongBuffer pPool = stack.mallocLong(1);
            vkCreateCommandPool(device, info, null, pPool);
            commandPool = pPool.get(0);
        }
    }

    private void createCommandBuffers() {
        commandBuffers = new ArrayList<>();
        try (MemoryStack stack = stackPush()) {
            VkCommandBufferAllocateInfo info = VkCommandBufferAllocateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO).commandPool(commandPool).level(VK_COMMAND_BUFFER_LEVEL_PRIMARY).commandBufferCount(swapChainFramebuffers.size());
            PointerBuffer pBufs = stack.mallocPointer(swapChainFramebuffers.size());
            vkAllocateCommandBuffers(device, info, pBufs);
            for (int i = 0; i < pBufs.capacity(); i++) commandBuffers.add(new VkCommandBuffer(pBufs.get(i), device));
        }
    }

    private void createSyncObjects() {
        try (MemoryStack stack = stackPush()) {
            VkSemaphoreCreateInfo semInfo = VkSemaphoreCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO);
            VkFenceCreateInfo fenceInfo = VkFenceCreateInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_FENCE_CREATE_INFO).flags(VK_FENCE_CREATE_SIGNALED_BIT);
            LongBuffer pSem1 = stack.mallocLong(1), pSem2 = stack.mallocLong(1), pFence = stack.mallocLong(1);
            vkCreateSemaphore(device, semInfo, null, pSem1);
            vkCreateSemaphore(device, semInfo, null, pSem2);
            vkCreateFence(device, fenceInfo, null, pFence);
            imageAvailableSemaphore = pSem1.get(0);
            renderFinishedSemaphore = pSem2.get(0);
            inFlightFence = pFence.get(0);
        }
    }

    public void drawFrame(UavState state) {
        try (MemoryStack stack = stackPush()) {
            vkWaitForFences(device, inFlightFence, true, Long.MAX_VALUE);
            vkResetFences(device, inFlightFence);

            IntBuffer pIdx = stack.ints(0);
            vkAcquireNextImageKHR(device, swapChain, Long.MAX_VALUE, imageAvailableSemaphore, VK_NULL_HANDLE, pIdx);
            int imageIndex = pIdx.get(0);

            // 1. PROJECTION MATRIX (Perspektif/Derinlik)
            // 45 derece FOV, 1280/720 aspect ratio
            Matrix4f projection = new Matrix4f().perspective((float) Math.toRadians(45.0f),
                    1280.0f / 720.0f, 0.1f, 100.0f);
            projection.m11(projection.m11() * -1); // Vulkan Y ekseni düzeltmesi

            // 2. VIEW MATRIX (Kamera Konumu)

            Matrix4f view = new Matrix4f().lookAt(new Vector3f(0, 2, -5),
                    new Vector3f(0, 0, 0),
                    new Vector3f(0, 1, 0));

            // 3. MODEL MATRIX (Drone'un kendi hareketi)
            Matrix4f model = new Matrix4f();
            if (state != null) {
                model.rotateX((float) Math.toRadians(state.pitch()))
                        .rotateZ((float) Math.toRadians(state.roll()))
                        .rotateY((float) Math.toRadians(state.heading()));
            }

            // 4. MVP OLUŞTURMA (Sıralama kritiktir: P * V * M)
            Matrix4f mvp = projection.mul(view).mul(model);

            VkCommandBuffer cb = commandBuffers.get(imageIndex);
            vkResetCommandBuffer(cb, 0);
            vkBeginCommandBuffer(cb, VkCommandBufferBeginInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO));

            VkClearValue.Buffer clear = VkClearValue.calloc(1, stack);
            clear.color().float32(0, 0.05f).float32(1, 0.05f).float32(2, 0.1f).float32(3, 1.0f); // Hafif lacivert gökyüzü

            VkRenderPassBeginInfo rpBegin = VkRenderPassBeginInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO)
                    .renderPass(renderPass).framebuffer(swapChainFramebuffers.get(imageIndex))
                    .renderArea(a -> a.extent(swapChainExtent)).pClearValues(clear);

            vkCmdBeginRenderPass(cb, rpBegin, VK_SUBPASS_CONTENTS_INLINE);
            vkCmdBindPipeline(cb, VK_PIPELINE_BIND_POINT_GRAPHICS, graphicsPipeline);

            FloatBuffer matrixBuffer = stack.mallocFloat(16);
            mvp.get(matrixBuffer);
            vkCmdPushConstants(cb, pipelineLayout, VK_SHADER_STAGE_VERTEX_BIT, 0, matrixBuffer);

            vkCmdDraw(cb, 4, 1, 0, 0);

            vkCmdEndRenderPass(cb);
            vkEndCommandBuffer(cb);

            VkSubmitInfo submit = VkSubmitInfo.calloc(stack).sType(VK_STRUCTURE_TYPE_SUBMIT_INFO).waitSemaphoreCount(1).pWaitSemaphores(stack.longs(imageAvailableSemaphore)).pWaitDstStageMask(stack.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT)).pCommandBuffers(stack.pointers(cb)).pSignalSemaphores(stack.longs(renderFinishedSemaphore));
            vkQueueSubmit(graphicsQueue, submit, inFlightFence);

            VkPresentInfoKHR present = VkPresentInfoKHR.calloc(stack).sType(VK_STRUCTURE_TYPE_PRESENT_INFO_KHR).pWaitSemaphores(stack.longs(renderFinishedSemaphore)).swapchainCount(1).pSwapchains(stack.longs(swapChain)).pImageIndices(pIdx);
            vkQueuePresentKHR(graphicsQueue, present);
        }
    }

    private int findQueueFamilies(VkPhysicalDevice device) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer count = stack.ints(0);
            vkGetPhysicalDeviceQueueFamilyProperties(device, count, null);
            VkQueueFamilyProperties.Buffer families = VkQueueFamilyProperties.malloc(count.get(0), stack);
            vkGetPhysicalDeviceQueueFamilyProperties(device, count, families);
            for (int i = 0; i < families.capacity(); i++) {
                if ((families.get(i).queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0) return i;
            }
            return 0;
        }

    }

    public void cleanup() {
        vkDeviceWaitIdle(device);
        if (graphicsPipeline != 0) vkDestroyPipeline(device, graphicsPipeline, null);
        if (pipelineLayout != 0) vkDestroyPipelineLayout(device, pipelineLayout, null);
        vkDestroyFence(device, inFlightFence, null);
        vkDestroySemaphore(device, renderFinishedSemaphore, null);
        vkDestroySemaphore(device, imageAvailableSemaphore, null);
        for (long fb : swapChainFramebuffers) vkDestroyFramebuffer(device, fb, null);
        vkDestroyCommandPool(device, commandPool, null);
        vkDestroyRenderPass(device, renderPass, null);
        for (long iv : swapChainImageViews) vkDestroyImageView(device, iv, null);
        vkDestroySwapchainKHR(device, swapChain, null);
        if (swapChainExtent != null) swapChainExtent.free();
        vkDestroyDevice(device, null);
        vkDestroySurfaceKHR(instance, surface, null);
        vkDestroyInstance(instance, null);
    }
}